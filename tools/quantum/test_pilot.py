import sqlite3
import unittest
from copy import deepcopy

from pilot import Quantum, register_pilot, sample, sample_input
from preview import preview


class TestCompany:
    company = 123

    def __init__(self):
        self.by_nif = {"00000000T": 17}
        self.records = []
        self.lost_response = False
        self.posts = 0
        self.hide_records = False

    def invoices(self):
        return [] if self.hide_records else deepcopy(self.records)

    def customer(self, nif):
        return self.by_nif.get(nif)

    def request(self, path, query=None, body=None):
        if path == "company/full":
            return {"company":{"regid_05":self.company}}
        if path.startswith("invoice/"):
            return {"invoices":[deepcopy(self.records[int(path.split("/")[1]) - 1])]}
        assert path == "invoice" and body is not None
        self.posts += 1
        record = deepcopy(body)
        if "customer" in record:
            nif = record.pop("customer")["nif"]
            self.by_nif[nif] = 31
            record["customerProviderId"] = 31
        record["id"] = len(self.records) + 1
        self.records.append(record)
        if self.lost_response:
            self.lost_response = False
            raise TimeoutError
        return {"id":record["id"]}


class PilotTest(unittest.TestCase):
    def setUp(self):
        self.db = sqlite3.connect(":memory:")
        self.addCleanup(self.db.close)
        self.remote = TestCompany()
        self.batch = sample("PRE-TEST", "2026-12-01")

    def send(self):
        return register_pilot(self.remote, self.batch, self.db, tax_code=0, city_code="08019")

    def test_two_receipts_three_lines_and_one_simulated_bank_credit(self):
        self.assertEqual((2,15000), (self.batch["count"], self.batch["totalMinor"]))
        self.assertEqual([2,1], [len(r["payload"]["line"]) for r in self.batch["invoices"]])
        self.send()
        self.send()
        self.assertEqual(2, self.remote.posts)
        self.assertEqual([17,31], [i["customerProviderId"] for i in self.remote.records])
        self.assertEqual(2, self.db.execute("SELECT COUNT(*) FROM operations WHERE status='verified'").fetchone()[0])
        # Simulated treasury fixture. Receipt assignment/reversal is performed on the Quantum web in PRE.
        balance = {i["id"]:i["installment"][0]["amount"] for i in self.remote.records}
        bank = {"test-credit-150":{key:value for key,value in balance.items()}}
        self.assertEqual(150, sum(bank["test-credit-150"].values()))
        self.assertEqual([60,90], list(balance.values()))
        for key, value in bank["test-credit-150"].items():
            balance[key] -= value
        balance[1] += 60
        self.assertEqual({1:60,2:0}, balance)
        self.assertEqual(1, len(bank))

    def test_lost_response_uses_readback_then_resumes(self):
        self.remote.lost_response = True
        with self.assertRaises(TimeoutError):
            self.send()
        self.remote.hide_records = True
        with self.assertRaisesRegex(ValueError, "needs reconciliation"):
            self.send()
        self.assertEqual(1,self.remote.posts)
        self.remote.hide_records = False
        self.send()
        self.assertEqual(2,self.remote.posts)

    def test_same_number_different_amount_or_holder_is_blocked(self):
        self.send()
        for field, wrong in [("totalAmount",61),("customerProviderId",23)]:
            original = self.remote.records[0][field]
            self.remote.records[0][field] = wrong
            with self.assertRaisesRegex(ValueError,"differs"):
                self.send()
            self.remote.records[0][field] = original
        self.assertEqual(2,self.remote.posts)

    def test_ambiguous_number_and_missing_reference_require_review(self):
        source, xml = sample_input("TEST", "2026-12-01")
        source["invoices"][1]["displayNumber"] = source["invoices"][0]["displayNumber"]
        result = preview(source, xml)
        self.assertFalse(result["ready"])
        self.assertEqual(["review", "review"], [r["status"] for r in result["invoices"]])
        del source["collections"][0]["invoiceId"]
        self.assertFalse(preview(source, xml)["ready"])

    def test_bank_control_sum_and_ledger_total_are_verified(self):
        source, xml = sample_input("TEST", "2026-12-01")
        with self.assertRaisesRegex(ValueError, "control sum"):
            preview(source, xml.replace("150.00", "149.00"))
        source["remittance"]["total"]["amountMinor"] -= 1
        self.assertFalse(preview(source, xml)["ready"])

    def test_journal_rejects_a_different_source_invoice_for_a_verified_number(self):
        self.send()
        self.batch["invoices"][0]["invoiceId"] = "different"
        with self.assertRaisesRegex(ValueError, "local reference differs"):
            self.send()

    def test_all_pages_are_required(self):
        class Pages(Quantum):
            def request(self,path,query=None,body=None):
                page=query["page"]
                return dict(actualPage=page, totalPages=2, invoicesQuantity=2, invoices=[{"id":page}])
        self.assertEqual([{"id":1},{"id":2}], Pages(123).invoices())


if __name__ == "__main__":
    unittest.main()
