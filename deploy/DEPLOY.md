# Putting the shop live

One server runs everything: the shop, the API and the database, behind HTTPS. The shop and the API share one
address, which the sign-in cookies need.

## What you need first

| What | Why |
| --- | --- |
| A Linux server with Docker (2 GB of memory or more) | Runs the three parts |
| A domain name whose DNS A record points at the server | Customers' address; HTTPS certificate |
| Ports 80 and 443 open on the server | Web traffic and the certificate |
| An email service with SMTP details | Sign-in codes and order emails. **Without it customers cannot sign in** |
| A Cloudinary account (recommended) | Photos of cloths, linings and buttons |

## First start

```sh
# on the server, with both projects cloned next to each other
git clone <backend repository>  tailor_backend_mds
git clone <frontend repository> tailor_frontend_mds
cd tailor_backend_mds/deploy
cp env.prod.example .env        # then fill it in
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml logs api | grep "Live site check"
```

The last line prints anything still missing. The first build takes several minutes.

## After the first start

1. Open `https://<your domain>/admin` and sign in with `ADMIN_EMAIL` and `ADMIN_PASSWORD`.
2. Change the password under **My account**, then delete `ADMIN_PASSWORD` from `deploy/.env` and run `up -d` again.
3. **Prices**: set the making charge for each garment and the canvas prices.
4. **Checkout**: set the delivery charge, the sales tax rate and the address that receives order emails.
5. Add cloths, linings and buttons with their prices and photos.
6. **Team**: add an account for each tailor.
7. Place a test order from another browser as a customer, check both emails arrive, then cancel it.

## New release

```sh
cd tailor_backend_mds && git pull
cd ../tailor_frontend_mds && git pull
cd ../tailor_backend_mds/deploy
docker compose -f docker-compose.prod.yml up -d --build
```

Database changes are applied by the API when it starts. Staff and customers stay signed in through a release.

## Backups

Everything that cannot be rebuilt is in two places: the database, and the uploaded photos if Cloudinary is not used.

```sh
# database, every night (keep the files somewhere other than this server)
docker compose -f docker-compose.prod.yml exec -T db pg_dump -U mds_tailor mds_tailor | gzip > backup-$(date +%F).sql.gz

# photos kept on the server
docker run --rm -v mds-tailor_uploads:/data -v "$PWD":/out alpine tar czf /out/uploads-$(date +%F).tgz -C /data .
```

Try restoring a backup once before you rely on it.

## Before taking real orders

- The privacy policy, terms of sale and cookie pages say what the business really does (returns, alterations,
  delivery times, business name and address).
- The sales tax rate in **Checkout** is the right one for where you deliver. The shop applies one rate to every
  order; if you deliver to places with different rates, ask your accountant how to handle it.
- The sending address in `MAIL_FROM` is verified with your email service (SPF and DKIM), or mail goes to spam.
- Run one instance of the API only: the limit on wrong sign-in attempts is kept in its memory.

## Hosting it another way

The shop is plain files (`npm run build`, then `dist/tailor_frontend_mds/browser`) and the API is one container.
Any host works if `/api` reaches the API **on the same address as the shop** and the headers in the frontend's
`Caddyfile` are sent. The API needs the settings listed in `docker-compose.prod.yml`.
