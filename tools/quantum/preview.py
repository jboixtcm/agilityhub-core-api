"""Build a Quantum invoice preview from one club's remittance, collections, invoices and pain.008."""
import argparse
from collections import Counter
from datetime import date
from decimal import Decimal
import json
from pathlib import Path
import xml.etree.ElementTree as ET


def check(condition, message):
    if not condition:
        raise ValueError(message)


def minor(money):
    check(money["currency"] == "EUR" and type(money["amountMinor"]) is int, "Expected EUR in integer cents")
    return money["amountMinor"]


def amount(cents):
    return float(Decimal(cents).scaleb(-2))


def quantum_date(iso):
    return date.fromisoformat(iso).strftime("%d/%m/%Y")


def identities(rows, club):
    selected = {}
    for r in rows:
        if r["clubId"] == club:
            key = r.get("_id", r.get("id"))
            check(key and key not in selected, f"Missing or repeated record {key}")
            selected[key] = r
    return selected


def bank_debits(xml, remittance):
    root = ET.fromstring(xml)
    header = root.find(".//{*}GrpHdr")
    check(header is not None and header.findtext("{*}MsgId") == remittance["messageId"], "Wrong bank file MsgId")
    debits = {}
    for block in root.findall(".//{*}PmtInf"):
        due = block.findtext("{*}ReqdColltnDt")
        for item in block.findall("{*}DrctDbtTxInf"):
            ref = item.findtext("{*}PmtId/{*}EndToEndId")
            value = item.find("{*}InstdAmt")
            check(ref and ref not in debits and value is not None and value.get("Ccy") == "EUR", f"Invalid bank debit {ref}")
            cents = Decimal(value.text) * 100
            check(cents == cents.to_integral_value() and cents > 0, f"Invalid bank amount {ref}")
            debits[ref] = (int(cents), due)
    check(len(debits) == int(header.findtext("{*}NbOfTxs")), "Bank transaction count differs")
    check(sum(x[0] for x in debits.values()) == Decimal(header.findtext("{*}CtrlSum")) * 100, "Bank control sum differs")
    return debits


def invoice_payload(invoice, number, due):
    check(number and number.strip(), "Missing issued invoice number")
    snapshot = invoice["memberSnapshot"]
    check(snapshot.get("taxId") and snapshot.get("fullName"), "Missing fiscal holder")
    lines = []
    bases = taxes = total = 0
    for line in invoice["lines"]:
        base, tax, gross = [minor(line[k]) for k in ("base", "tax", "total")]
        check(line["description"] and base + tax == gross, "Invalid fiscal line")
        bases += base
        taxes += tax
        total += gross
        lines.append(dict(description=line["description"], quantity=1, base=amount(base), amount=amount(gross),
                          percentage=float(Decimal(str(line["taxPercent"])))))
    check(lines and (bases, taxes, total) == tuple(minor(invoice[k]) for k in ("base","tax","total")), "Fiscal totals differ")
    return dict(type="C", seriesAndNumber=number, invoiceDate=quantum_date(invoice["issueDate"]),
                totalAmountWithoutTaxes=amount(bases), totalAmount=amount(total), currency="EUR",
                line=lines, installment=[dict(date=quantum_date(due), amount=amount(total))])


def preview(snapshot, xml):
    rem = snapshot["remittance"]
    club, rem_id = rem["clubId"], rem.get("_id", rem.get("id"))
    check(club and rem_id, "Missing club or remittance ID")
    collections, invoices = (identities(snapshot[key], club) for key in ("collections","invoices"))
    bank = bank_debits(xml, rem)
    ids = rem["collectionIds"]
    issues, rows = [], []
    numbers = Counter(i.get("displayNumber") for i in invoices.values())
    invoice_refs = Counter(collections[c].get("invoiceId") for c in ids if c in collections)
    bank_refs = Counter(collections[c].get("endToEndId") for c in ids if c in collections)
    if not (len(set(ids)) == len(ids) == len(bank) == rem["count"]):
        issues.append("Remittance count or collection identities differ")
    if sum(v[0] for v in bank.values()) != minor(rem["total"]) or set(bank) != set(bank_refs):
        issues.append("Bank total or debit identities differ")
    for cid in ids:
        row = dict(collectionId=cid)
        rows.append(row)
        try:
            c = collections[cid]
            iid, ref = c["invoiceId"], c["endToEndId"]
            row.update(invoiceId=iid, endToEndId=ref)
            i = invoices[iid]
            number = i["displayNumber"]
            row.update(invoiceId=iid, endToEndId=ref, number=number)
            check(c["remittanceId"] == rem_id and c["provider"] == "SEPA_XML", "Wrong remittance or provider")
            check(invoice_refs[iid] == bank_refs[ref] == numbers[number] == 1, "Ambiguous invoice number, collection or bank reference")
            cents, due = bank[ref]
            check(cents == minor(c["amount"]) == minor(i["total"]), "Debit and invoice differ")
            check(due == rem["requestedCollectionDate"], "Bank collection date differs")
            row.update(payload=invoice_payload(i, number, due), nif=i["memberSnapshot"]["taxId"],
                       holder=i["memberSnapshot"]["fullName"], status="awaiting_quantum_lookup")
        except (KeyError, TypeError, ValueError, ArithmeticError) as error:
            row.update(status="review", issue=str(error))
    return dict(clubId=club, remittanceId=rem_id, messageId=rem["messageId"], count=len(ids),
                totalMinor=minor(rem["total"]), issues=issues, invoices=rows,
                ready=bool(rows) and not issues and all(r["status"] != "review" for r in rows))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("snapshot", type=Path)
    parser.add_argument("pain008", type=Path)
    args = parser.parse_args()
    result = preview(json.loads(args.snapshot.read_text()), args.pain008.read_bytes())
    print(json.dumps(result, indent=2, ensure_ascii=False))
    return 0 if result["ready"] else 2


if __name__ == "__main__":
    raise SystemExit(main())
