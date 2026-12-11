"""Prepare or run the two fictional Quantum PRE invoices. Never sends a bank transaction."""
import argparse
from copy import deepcopy
from datetime import date, datetime
from decimal import Decimal
import json
import os
from pathlib import Path
import sqlite3
from urllib.parse import quote, urlencode
from urllib.request import Request, build_opener, HTTPRedirectHandler

from preview import check, preview

PRE = "https://dev.quantumeconomics.es/contabilidad/ws"


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        return None


class Quantum:
    def __init__(self, company):
        self.company = company
        self.http = build_opener(NoRedirect())

    def request(self, path, query=None, body=None):
        params = urlencode(dict(companyId=self.company, **(query or {})))
        req = Request(f"{PRE}/{path}?{params}", headers={"Authorization":"API-KEY " + os.environ["QUANTUM_PRE_KEY"],
                      "Accept":"application/json","Content-Type":"application/json"},
                      data=None if body is None else json.dumps(body, allow_nan=False).encode())
        with self.http.open(req, timeout=30) as response:
            result = json.load(response, parse_float=Decimal)
        check(result.get("error", {}).get("errorCode") == 0, f"Quantum error at {path.split('/')[0]}")
        return result

    def customer(self, nif):
        result = self.request("customer/nif/" + quote(nif, safe=""))["customers"]
        check(isinstance(result, list) and len(result) <= 1, "Ambiguous fiscal holder")
        if result:
            check(result[0]["nif"].upper() == nif.upper(), "Unexpected fiscal holder")
            return int(result[0]["customerId"])
        return None

    def invoices(self):
        page, rows = 1, []
        while True:
            result = self.request("invoice", dict(type="C",page=page))
            check(result["actualPage"] == page and isinstance(result["invoices"], list), "Incomplete invoice page")
            rows.extend(result["invoices"])
            if page >= result["totalPages"]:
                check(len(rows) == result["invoicesQuantity"] and len({r["id"] for r in rows}) == len(rows), "Incomplete invoice list")
                return rows
            page += 1


def sample_input(series, day):
    def money(value):
        return dict(amountMinor=value, currency="EUR")
    rem = dict(id="pilot", clubId="fixture", messageId="PILOT-150", requestedCollectionDate=day,
               collectionIds=["c1","c2"], count=2, total=money(15000))
    snapshot = dict(remittance=rem, collections=[], invoices=[])
    debits = []
    for index, parts in enumerate(([2000,4000],[9000]), 1):
        number, iid, cid = f"{series}-{index:04}", f"i{index}", f"c{index}"
        gross = sum(parts)
        snapshot["collections"].append(dict(id=cid, clubId="fixture", remittanceId="pilot", invoiceId=iid,
                 provider="SEPA_XML", endToEndId=iid, amount=money(gross)))
        snapshot["invoices"].append(dict(id=iid, clubId="fixture", displayNumber=number, issueDate=day,
                 memberSnapshot=dict(taxId=["00000000T","00000001R"][index-1], fullName=f"Quantum Test {index}"),
                 lines=[dict(description=f"Pilot {n}", base=money(p), tax=money(0), total=money(p), taxPercent=0)
                        for n,p in enumerate(parts,1)], base=money(gross), tax=money(0), total=money(gross)))
        debits.append(f'<DrctDbtTxInf><PmtId><EndToEndId>{iid}</EndToEndId></PmtId><InstdAmt Ccy="EUR">{gross//100}.00</InstdAmt></DrctDbtTxInf>')
    xml = f"<Document><GrpHdr><MsgId>PILOT-150</MsgId><NbOfTxs>2</NbOfTxs><CtrlSum>150.00</CtrlSum></GrpHdr><PmtInf><ReqdColltnDt>{day}</ReqdColltnDt>{''.join(debits)}</PmtInf></Document>"
    return snapshot, xml


def sample(series, day):
    return preview(*sample_input(series, day))


def register_pilot(remote, batch, db, tax_code, city_code):
    check(batch["ready"], "Unresolved local preview")
    company = remote.company
    year = datetime.strptime(batch["invoices"][0]["payload"]["invoiceDate"], "%d/%m/%Y").year
    company_data = remote.request("company/full", dict(empresa=company,year=year))["company"]
    check(str(company_data["regid_05"]) == str(company), "Unexpected PRE company")
    db.execute("""CREATE TABLE IF NOT EXISTS operations
        (environment TEXT, company INTEGER, number TEXT, club TEXT, remittance TEXT, invoice TEXT,
         amount TEXT, status TEXT, remote_id INTEGER, PRIMARY KEY(environment,company,number))""")
    existing = remote.invoices()
    for index, row in enumerate(batch["invoices"]):
        payload = deepcopy(row["payload"])
        number = payload["seriesAndNumber"]
        key = (PRE, company, number)
        matches = [r for r in existing if r["seriesAndNumber"] == number]
        check(len(matches) <= 1, f"{number}: duplicate number in PRE")
        customer = remote.customer(row["nif"])
        local_reference = (batch["clubId"], batch["remittanceId"], row["invoiceId"], str(payload["totalAmount"]))
        previous = db.execute("""
            SELECT status,remote_id,club,remittance,invoice,amount FROM operations
            WHERE environment=? AND company=? AND number=?
            """, key).fetchone()
        if previous:
            check(previous[2:] == local_reference, f"{number}: local reference differs from previous submission")
        if matches:
            remote_id = matches[0]["id"]
            if previous and previous[1] is not None:
                check(previous[1] == remote_id, f"{number}: verified remote identity changed")
        else:
            check(previous is None, f"{number}: previous submission needs reconciliation")
            if index == 0:
                check(customer is not None, f"{number}: create the first fictional customer in PRE first")
            else:
                check(customer is None, f"{number}: expected a new fictional customer")
            if customer is None:
                payload["customer"] = dict(nif=row["nif"],name=row["holder"],countryISO="ES",cityCode=city_code)
            else:
                payload["customerProviderId"] = customer
            for line in payload["line"]:
                line["taxCode"] = tax_code
            # Commit before making the request. A timeout or a second process cannot duplicate this POST.
            with db:
                db.execute("INSERT INTO operations VALUES(?,?,?,?,?,?,?,'pending_verification',NULL)",
                           (*key,*local_reference))
            remote_id = remote.request("invoice", body=payload)["id"]
        result = remote.request("invoice/" + str(int(remote_id)))["invoices"]
        customer = remote.customer(row["nif"])
        check(customer is not None and len(result) == 1, f"{number}: ambiguous readback")
        invoice = result[0]
        check(invoice["id"] == remote_id and invoice["type"] == "C" and invoice["seriesAndNumber"] == number
              and int(invoice["customerProviderId"]) == customer and Decimal(str(invoice["totalAmount"])) == Decimal(str(payload["totalAmount"]))
              and invoice["invoiceDate"] == payload["invoiceDate"], f"{number}: invoice identity or amount differs")
        expected = payload["installment"][0]
        payments = invoice.get("installment", [])
        check(len(payments) == 1 and payments[0]["date"] == expected["date"]
              and Decimal(str(payments[0]["amount"])) == Decimal(str(expected["amount"])),
              f"{number}: installment differs")
        with db:
            db.execute("""INSERT INTO operations VALUES(?,?,?,?,?,?,?,'verified',?)
                       ON CONFLICT(environment,company,number) DO UPDATE SET status='verified',remote_id=excluded.remote_id""",
                       (*key,*local_reference,remote_id))
    return dict(invoices="verified", bankAssignment="awaiting_web_verification", bankRemittance="awaiting_web_verification")


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--series")
    p.add_argument("--date", default="2026-12-01")
    p.add_argument("--register-pre", action="store_true")
    p.add_argument("--company",type=int)
    p.add_argument("--journal",type=Path)
    p.add_argument("--tax-code",type=int)
    p.add_argument("--city-code")
    args = p.parse_args()
    batch = sample(args.series or "PILOT", date.fromisoformat(args.date).isoformat())
    if args.register_pre:
        if not (args.company and args.journal and args.tax_code is not None and args.city_code and args.series and args.series.strip()):
            p.error("PRE registration requires the test company, shared journal path, agreed series, tax code and city code")
        with sqlite3.connect(args.journal) as db:
            print(json.dumps(register_pilot(Quantum(args.company), batch, db, args.tax_code, args.city_code)))
    else:
        print(json.dumps(batch, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
