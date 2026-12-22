"""Exercise trade concurrency against the local API and Docker MySQL."""
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from http.cookiejar import CookieJar
from pathlib import Path
from urllib.error import HTTPError
from urllib.request import Request, HTTPCookieProcessor, build_opener, urlopen
import json
import uuid

BASE = "http://127.0.0.1:8080"


def call(path, data=None, cookie="", key=None, method=None):
    headers = {"Content-Type": "application/json", "Cookie": cookie}
    if key:
        headers["Idempotency-Key"] = key
    request = Request(BASE + path, None if data is None else json.dumps(data).encode(), headers, method=method)
    try:
        with urlopen(request, timeout=20) as response:
            payload = response.read()
            return response.status, json.loads(payload) if payload else None
    except HTTPError as error:
        return error.code, error.read().decode()


def login(name):
    jar = CookieJar()
    with build_opener(HTTPCookieProcessor(jar)).open(Request(
            BASE + "/login", json.dumps({"identifier": name, "password": "Atelier1234"}).encode(),
            {"Content-Type": "application/json"}), timeout=20):
        return "; ".join(f"{cookie.name}={cookie.value}" for cookie in jar)


def listing(seller, kind, name):
    boundary = uuid.uuid4().hex
    photo = (Path(__file__).parent / "images/webp/user_001.webp").read_bytes()
    body = (f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="verify.webp"\r\n'
            'Content-Type: image/webp\r\n\r\n').encode() + photo + f'\r\n--{boundary}--\r\n'.encode()
    with urlopen(Request(BASE + "/market/trades/images", body,
                         {"Content-Type": "multipart/form-data; boundary=" + boundary, "Cookie": seller}), timeout=20) as response:
        image_id = json.load(response)["id"]
    draft = {"kind": kind, "title": name, "description": "Automated local test", "price": 10000, "imageIds": [image_id]}
    if kind == "AUCTION":
        now = datetime.now(timezone(timedelta(hours=9))).replace(tzinfo=None)
        draft.update(startsAt=(now-timedelta(minutes=1)).isoformat(), endsAt=(now+timedelta(minutes=3)).isoformat())
    status, result = call("/market/trades", draft, seller)
    assert status == 201, (status, result)
    return result["listing"]["id"]


def race(path, data, buyers):
    with ThreadPoolExecutor(max_workers=24) as pool:
        return list(pool.map(lambda i: call(path, data, buyers[i % len(buyers)], f"race-{i}"), range(100)))


def main():
    seller = login("mom_jihoo7")
    buyers = [login("dalki_09"), login("mini_artist")]
    marker = "trade-smoke-" + uuid.uuid4().hex[:8]
    sale = listing(seller, "SALE", marker)
    auction = listing(seller, "AUCTION", marker)
    print(f"Fixtures: sale={sale}, auction={auction}", flush=True)
    assert call(f"/market/trades/{sale}/orders", {}, seller, "self")[0] == 403
    assert call(f"/market/trades/{auction}/bids", {"amount": 10000}, seller, "self")[0] == 403
    orders = race(f"/market/trades/{sale}/orders", {}, buyers)
    assert sorted(status for status, _ in orders) == [201] + [409] * 99, orders[:3]
    winner, (_, order) = next((i, response) for i, response in enumerate(orders) if response[0] == 201)
    assert call(f"/market/trades/{sale}/orders", {}, buyers[winner % 2], f"race-{winner}")[1]["id"] == order["id"]
    payments = [call(f"/market/orders/{order['id']}/demo-payment", {"approved": True}, buyers[winner % 2], "pay") for _ in range(2)]
    assert all(status == 200 and body["status"] == "PAID" for status, body in payments), payments
    bids = race(f"/market/trades/{auction}/bids", {"amount": 10000}, buyers)
    assert sorted(status for status, _ in bids) == [201] + [409] * 99, bids[:3]
    assert len(call(f"/market/trades/{auction}/bids")[1]) == 1
    print("100 sale requests: one reservation. 100 equal bids: one accepted. Payment replay kept one result.")


if __name__ == "__main__":
    main()
