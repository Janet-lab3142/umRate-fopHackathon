# UM-Rate

UM-Rate is a review website for Universiti Malaya students. Students rate and review campus **courses**, **cafes**, **study spots** and **student parties**, read an AI-written summary of what other students said, and suggest new listings. Admins moderate flagged reviews and suggestions.

The backend is plain Java (JDK 17 or newer, no external libraries). The frontend is a single page in `web/`, served by the Java server.

## Features

| Area | What it does |
|---|---|
| Sign up and login | Matric number (exactly 8 digits) and UM Siswamail (`@siswa.um.edu.my`). Passwords are stored as SHA-256 hashes. |
| Ratings | Every category has 4 criteria scored 1 to 5, plus a comment of 10 to 500 characters. One review per student per item. |
| Student parties | One review per party **per semester**, and the reviewer is always shown as Anonymous. |
| Helpful votes | One vote per student per review. Pressing Helpful again removes the vote. |
| Reports | A student can report someone else's review once. |
| Photos | Optional photo on a review, up to 2 MB, sent as Base64. Parties never take a photo. |
| AI moderation | Each new or edited comment is checked: **OK**, **FLAG** (saved as flagged for an admin) or **BLOCK** (rejected). |
| AI summary | Items with 3 or more visible reviews get a pros / cons / verdict summary. |
| Suggestions | Students suggest new listings. At most 3 waiting suggestions each. Admins add or reject them. |
| Admin desk | Review flagged comments, manage items, handle suggestions. |

## Run

From the project folder (so `data/` and `web/` are found):

```
javac -d out src/umrate/*.java src/umrate/*/*.java
java -cp out umrate.Main
```

Then open http://localhost:8080.

## Demo accounts

| Role | Matric no. | Password |
|---|---|---|
| Student | `22102345` | `demo1234` |
| Admin | `00000001` | `admin1234` |

These are in `data/users.txt`. Accounts created on the sign-up page are written to the same file.

## AI setup (ILMU)

The AI features use the [ILMU API](https://docs.ilmu.ai) from YTL AI Labs (standard Chat Completions format, hosted in Malaysia). The default model is `ilmu-mini-v3.3`.

1. Create an API key in the ILMU console (it starts with `sk-`).
2. Give the key to the server in one of two ways:
    - environment variable: `set ILMU_API_KEY=sk-...` (Windows cmd) or `$env:ILMU_API_KEY="sk-..."` (PowerShell)
    - a file named `apikey.txt` in the project folder containing only the key
3. Start the server. The start-up line says `AI online` when a key was found.
4. Optional: set `ILMU_MODEL` to use another model, for example `ilmu-v3.1`.

**No key, or the AI is down?** The demo does not freeze. Moderation falls back to a word list (insults are blocked, serious claims such as "scam" are flagged) and the summary shows "AI summary unavailable".

Never commit the key. `apikey.txt` and `out/` are in `.gitignore`.

## Sign-up email code (OTP)

Sign-up has two steps: the student presses **Send code to my Siswamail**, then types the 6-digit code from that email. The Siswamail must be the student's own: `<matric no.>@siswa.um.edu.my`. A code is valid for 10 minutes, allows 5 tries, and a new one can be asked for once a minute.

To send real emails, give the server a sender account (a Gmail account works):

1. On that Google account, turn on 2-Step Verification, then create an **App password**.
2. Either set `UMRATE_SMTP_USER` and `UMRATE_SMTP_PASS`, or create `smtp.txt` in the project folder with two lines: the sender email, then the app password.
3. Start the server and sign up. The server console says `emailed to ...`.

**No sender account?** The code is printed in the server console instead (`[sign-up code, demo mode] ... -> 123456`), so sign-up still works for the demo. Never commit `smtp.txt` (it is in `.gitignore`).

## Project layout

| Folder | Contents |
|---|---|
| `src/umrate/model` | `RateableItem` with subclasses `Course`, `Cafe`, `StudySpot`, `StudentParty`; `User` with subclasses `Student`, `Admin`; `Review`, `Suggestion`, `Session` |
| `src/umrate/manager` | `UserManager`, `ItemManager`, `ReviewManager`, `SuggestionManager`: all business rules |
| `src/umrate/storage` | `FileHandler`: reads and writes every text file in `data/` |
| `src/umrate/exception` | `UMRateException` and its subclasses (one per rule a user can break) |
| `src/umrate/ai` | `AIService`: moderation, summary, offline fallback |
| `src/umrate/mail` | `Mailer`: emails the 6-digit sign-up code (or prints it in demo mode) |
| `src/umrate/api` | `ApiServer` (HTTP routes under `/api/`), `JsonUtil` |
| `data/` | Text-file storage. `photos/` holds review photos |
| `web/` | The frontend, served at `/` |
| `docs/` | Frontend notes for teammates |

## Design notes

- **Inheritance and polymorphism.** `RateableItem` and `User` are parents with subclasses. Subclasses override (`@Override`) `getCriteria`, `calculateOverallScore`, `checkCanRate`, `getReviewerDisplayName`, `getFilters`, `matchesFilter` and `toFileLine`, so a party can change the "one review" rule and hide the reviewer name, and each category has its own quick filters, without special cases elsewhere.
- **All processing in Java.** The web page only shows what the API returns: scores, star distribution, score by semester, quick filters, ranking, search results and every rule check (each error shows the Java exception that was thrown).
- **No `java.util` collections.** Everything is stored in plain arrays with counters (`java.util.Base64` is used for photos only, and it is not a collection).
- **Custom exceptions.** Errors the user can cause are thrown as exceptions and turned into JSON in one place in `ApiServer`. Nothing returns `null` or `false` to mean an error.
- **Text-file storage.** One `|`-separated line per record, loaded at start-up and saved after every change.

## Data files

| File | Holds |
|---|---|
| `users.txt` | `ROLE`, matric no., name, password hash, Siswamail (5th field, for accounts made on the sign-up page) |
| `items.txt` | Courses, cafes, study spots and parties |
| `details.txt` | Photo, facts and tags of each item: `F001\|PHOTO\|f4`, `F001\|FACT\|Price\|RM5 to RM10`, `F001\|TAG\|cheap` |
| `reviews.txt` | Reviews with scores, status, date, optional photo and comment |
| `votes.txt` | Helpful votes (review id, matric no.) |
| `reports.txt` | Reports (review id, matric no., reason) |
| `suggestions.txt` | Suggested listings and their supporters |
| `config.txt` | `currentSemester=...` |

## Matric numbers

A matric number is exactly **8 digits**, the same on sign-up and login. The admin demo account uses `00000001` so it passes the same check.
