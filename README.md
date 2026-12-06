# Balboy Clothing

Streetwear e-commerce platform: **Smart. African. Ambitious.**

**Live site:** https://balboy-clothing.onrender.com

> Hosted on Render's free plan. If the site has been idle, the first load can take up to a minute while it wakes up.

## Features

**Customers**
- Browse and search products by department, category, size, colour and price
- Product pictures, sizes and colours, guest cart that is kept when you sign in
- Checkout with Visa, Apple Pay or Google Pay (payment is simulated, no real money is charged)
- Receipt and tax invoice (15% VAT), order tracking, e-mail updates
- Contact us form, newsletter sign-up
- Sign-in page remembers previously used e-mail addresses on that device
- Friendly error pages and a phone-friendly layout

**Admin and employees**
- Live dashboard, live notifications (orders, payments, messages, e-mails, security)
- Orders: expandable order history, status updates with e-mail to the customer
- Messages: read customer questions and reply by e-mail
- Login activity: who signed in and out, when, from which IP, and failed attempts
- Products, customers, employees, subscribers and footer pages management

## Technology

- Java 17, Jakarta Servlet and JSP, Apache Tomcat 10.1
- PostgreSQL (hosted on Render)
- Docker, deployed on Render
- Built with NetBeans

## Project structure

```
src/        Java code (com.balboy.dao, filter, model, servlet, util)
web/        JSP pages, CSS, images, WEB-INF (web.xml, jspf, libraries)
Dockerfile  Builds and runs the app on Tomcat
```

## Run it yourself

The app reads its database login from environment variables:

| Variable | Example |
|---|---|
| `DB_URL` | `jdbc:postgresql://HOST:5432/DATABASE` |
| `DB_USER` | your database user |
| `DB_PASS` | your database password |

Optional, to send real e-mails: `SMTP_HOST`, `SMTP_USER`, `SMTP_PASS`, `SMTP_PORT`, `SMTP_FROM`.
Without them, e-mails are only saved in the admin **Emails** page.

Build and run with Docker:

```bash
docker build -t balboy .
docker run -p 10000:10000 -e DB_URL=... -e DB_USER=... -e DB_PASS=... balboy
```

Then open http://localhost:10000

## Notes

- Payment is a demonstration only. Use the test card `4111 1111 1111 1111`.
- Create the first admin account in the database and change its password after the first sign-in.
