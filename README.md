# UM-Rate (Java backend skeleton)

Every class, method name and file format from the spec is already here. Method bodies say `// TODO Member X` and throw `UnsupportedOperationException` until someone writes them. The project compiles as it is; it stops at the first TODO when you run it.

## Run

From this `um-rate/` folder (JDK 17 or newer):

```
javac -d out src/umrate/*.java src/umrate/*/*.java
java -cp out umrate.Main
```

Then open http://localhost:8080. To turn the AI on, set the environment variable `UMRATE_AI_KEY` first. Without it, AIService uses the offline fallback.

Demo logins in `data/users.txt`: student `U2102345` / `demo1234`, admin `A0000001` / `admin1234` (passwords are stored as SHA-256).

## Folders

| Folder | What is in it |
|---|---|
| `src/umrate/model` | `RateableItem` → `Course`, `Cafe`, `StudySpot`, `StudentParty`; `User` → `Student`, `Admin`; `Review`; `Session`; `Suggestion` (R17) |
| `src/umrate/exception` | `UMRateException` and its 19 subclasses (done; just throw them) |
| `src/umrate/manager` | `UserManager`, `ItemManager`, `ReviewManager`, `SuggestionManager` (arrays + counters, all the rules) |
| `src/umrate/storage` | `FileHandler`: every txt file in `data/` |
| `src/umrate/ai` | `AIService`: moderation + summary + offline fallback |
| `src/umrate/api` | `ApiServer` (routes listed in a comment), `JsonUtil` |
| `data/` | Sample txt files. `photos/` is only for R14 |
| `web/` | Copy of the locked prototype. Member D swaps its sample data for `fetch()` calls to `/api/...` |

## Who writes what

| Member | Files |
|---|---|
| A: data model, inheritance, file I/O | everything in `model/` except `Session`, and `storage/FileHandler` |
| B: business rules, exceptions | `manager/*` |
| C: AI + API | `ai/AIService`, `api/ApiServer`, `api/JsonUtil`, `model/Session` |
| D: frontend | `web/` |

## Order (spec section 11)

1. A: model classes + `FileHandler` load/save for users, items, reviews. Test that data survives a restart.
2. B: `UserManager` then `ItemManager` then `ReviewManager.addReview`.
3. C: `ApiServer` login + items + reviews routes, then `AIService`.
4. D: connect the pages to the API, starting with Cafe only (login → list → detail → rate).
5. Then the other 3 categories, party rules, Admin, Helpful votes, AI.
6. Last: trigger every exception from the UI once, for the video.

## Rules for everyone

- No `java.util` collections (`ArrayList`, `HashMap`, `List`...). Use an array + a counter. `java.util.Base64` is fine (R14 only), it is not a collection.
- Don't rename the polymorphic methods (`getCriteria`, `calculateOverallScore`, `checkCanRate`, `getReviewerDisplayName`, `toFileLine`). The report points at them.
- Throw the custom exceptions; never return `null` or `false` to mean an error that the user should see.
- Never commit the AI key. `apikey.txt` and `out/` are in `.gitignore`.
