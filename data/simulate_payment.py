"""Giả lập SePay báo có tiền vào, để thử thanh toán khi chạy trên máy.

Chạy: python simulate_payment.py <mã đơn> <số tiền>
Ví dụ: python simulate_payment.py NT261228K7M3P 2000000
Khóa ký và số tài khoản được đọc từ file .env ở thư mục gốc của dự án.
"""

import hashlib
import hmac
import json
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

URL = "http://localhost:8080/api/webhooks/sepay"


def read_env():
    values = {}
    for line in (Path(__file__).parent.parent / ".env").read_text(encoding="utf-8").splitlines():
        if "=" in line and not line.lstrip().startswith("#"):
            name, value = line.split("=", 1)
            values[name.strip()] = value.strip()
    return values


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    order_code, amount = sys.argv[1], int(sys.argv[2])
    env = read_env()
    secret = env.get("SEPAY_WEBHOOK_SECRET")
    if not secret:
        sys.exit("Hãy điền SEPAY_WEBHOOK_SECRET trong file .env rồi chạy lại backend")

    now = int(time.time())
    body = json.dumps({
        "id": time.time_ns() // 1_000_000, "gateway": env.get("SEPAY_BANK", ""),
        "transactionDate": time.strftime("%Y-%m-%d %H:%M:%S"), "accountNumber": env.get("SEPAY_ACCOUNT_NUMBER", ""),
        "subAccount": None, "code": None, "content": order_code, "transferType": "in", "description": "Giả lập",
        "transferAmount": amount, "accumulated": 0, "referenceCode": "GIALAP",
    }, ensure_ascii=False).encode()
    signature = hmac.new(secret.encode(), f"{now}.".encode() + body, hashlib.sha256).hexdigest()
    request = urllib.request.Request(URL, data=body, headers={
        "Content-Type": "application/json", "X-SePay-Timestamp": str(now), "X-SePay-Signature": "sha256=" + signature})
    # Gọi thẳng vào máy mình, không đi qua proxy
    opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
    try:
        with opener.open(request) as response:
            print(response.status, response.read().decode())
    except urllib.error.HTTPError as error:
        print(error.code, error.read().decode())


if __name__ == "__main__":
    main()
