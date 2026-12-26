# VNPay Sandbox setup

The checkout now supports COD and VNPay. The app creates a pending order and payment record before redirecting the customer to VNPay. The payment record ID is used as the unique `vnp_TxnRef`; callback values are signature-checked and the amount is compared with the stored order payment before the payment status is changed.

## Merchant settings

Put the sandbox credentials in the environment where Spring Boot runs. Do not commit the HashSecret:

```text
VNPAY_TMN_CODE=<sandbox merchant code>
VNPAY_HASH_SECRET=<sandbox hash secret>
VNPAY_PAYMENT_URL=https://sandbox.vnpayment.vn/paymentv2/vpcpay.html
VNPAY_PUBLIC_BASE_URL=https://<public-tunnel>
```

For a local app listening on port 8080, start a public tunnel that forwards to `http://localhost:8080`. Set its HTTPS origin as `VNPAY_PUBLIC_BASE_URL`. The app builds these callback URLs from that value:

```text
Return: https://<public-tunnel>/payment/vnpay/return
IPN:    https://<public-tunnel>/payment/vnpay/ipn
```

Set the IPN URL in the VNPay merchant/terminal settings. The IPN URL is a backend endpoint, not a customer-facing page. VNPay must be able to reach it from the Internet. The Return URL is the browser destination after payment. If the tunnel address changes, update `VNPAY_PUBLIC_BASE_URL` and the VNPay merchant setting.

## Local flow

1. The customer chooses VNPay at checkout. The app creates the order, reserves its stock by reducing inventory, records a pending payment, clears the cart, and redirects to the sandbox payment page.
2. VNPay returns the customer to `/payment/vnpay/return` and sends its server notification to `/payment/vnpay/ipn`.
3. Both callbacks validate the HMAC-SHA512 signature, merchant code, payment reference, and amount. The IPN endpoint returns the VNPay `RspCode`/`Message` acknowledgement.
4. A successful payment is recorded as `SUCCESS`. A failed payment is recorded as `FAILED`; the order remains pending so the customer can retry with a new payment reference or cancel the order. Cancelling a pending order uses the existing order flow to restore its stock.

The configured default is the VNPay sandbox. Production credentials and URLs must replace these only after VNPay enables the merchant for production.

## Windows quick tunnel

Start the Spring Boot app on port 8080, open a second PowerShell window, and run the installed Cloudflare Tunnel client:

```powershell
& 'C:\Program Files (x86)\cloudflared\cloudflared.exe' tunnel --url http://localhost:8080
```

Copy the `https://...trycloudflare.com` address it prints. Set `VNPAY_PUBLIC_BASE_URL` to that origin in the app's run configuration, restart the app, and configure the corresponding `/payment/vnpay/ipn` address in the VNPay merchant portal. Keep the tunnel window open while testing.
