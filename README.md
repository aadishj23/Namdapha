# Namdapha

Website for Namdapha National Park: park information, wildlife, tourism guides, news, events and a public photo gallery, with an admin panel for managing content.

**Live site:** [Link](https://namdapha.aadishjain.dev)

## Tech stack

| Part | Built with |
| --- | --- |
| [Frontend](frontend) | React 18, TypeScript, Vite, Tailwind CSS |
| [Backend](namdapha-backend) | Java 17, Spring Boot 3.4, Spring Security (JWT) |
| Database | MongoDB |
| Image storage | Cloudinary |
| Email | Resend |
| Hosting | Vercel (the backend runs from its Dockerfile) |

## Run locally

You need Node.js, Java 17, Maven, and accounts for MongoDB, Cloudinary and Resend.

### Backend

```bash
cd namdapha-backend
cp .env.example .env   # then fill in the values
mvn spring-boot:run
```

The API runs at http://localhost:8080.

| Variable | Description |
| --- | --- |
| `MONGODB_URI` | MongoDB connection string |
| `MONGODB_DATABASE` | Database name |
| `CLOUDINARY_URL` | Cloudinary URL, `cloudinary://<key>:<secret>@<cloud>` |
| `ADMIN_EMAIL` | The only email allowed to log in as admin; receives password reset OTPs |
| `JWT_SECRET` | Signs login tokens; at least 32 characters. Generate with `openssl rand -hex 32` |
| `RESEND_API_KEY` | Resend API key |
| `RESEND_FROM` | Sender address on a domain verified in Resend. If unset, Resend's test sender is used, which only delivers to the Resend account owner's email |
| `PORT` | Optional. Defaults to 8080 locally and 80 in the Docker image |

### Frontend

```bash
cd frontend
cp .env.example .env   # then fill in the values
npm install
npm run dev
```

The site runs at http://localhost:5173.

| Variable | Description |
| --- | --- |
| `VITE_BACKEND_URL` | Backend URL without a trailing slash, e.g. `http://localhost:8080` |
| `VITE_ADMIN_EMAIL` | Same value as the backend's `ADMIN_EMAIL` |

### First admin account

There is no sign-up page. Add a document to the `admins` collection with `email` set to your `ADMIN_EMAIL` and a temporary `password`, then restart the backend, which replaces the plain-text password with a BCrypt hash. Log in at `/admin`.

## Deploy to Vercel

The frontend and backend are two Vercel projects created from this repository.

1. **Backend:** set Root Directory to `namdapha-backend`. If Vercel does not detect the Dockerfile, choose the Container preset. Add all the backend variables except `PORT`.
2. **Frontend:** set Root Directory to `frontend`, and set `VITE_BACKEND_URL` to the backend's URL. Redeploy after changing it, because Vite reads it at build time.

Also check that:

- MongoDB accepts connections from Vercel, whose IP addresses are not fixed by default.
- Any new frontend domain is added to the allowed origins in both `SecurityConfig.java` and `CorsConfig.java`.

Vercel limits request bodies to 4.5 MB, so the frontend compresses images over 4 MB before uploading them.
