# UM-Rate Frontend Interaction Spec (machine-readable)

Source of truth: `web/index.html` (byte-identical to `um-rate-prototype.html`). Single file; all JS is inline in one `<script>`.
Backend contract source: `src/umrate/api/ApiServer.java` (route comment block), `src/umrate/exception/*.java`, `src/umrate/ai/AIService.java`.
Current state: frontend runs on in-memory sample data in the global `state` object. Every row marked `BACKEND` below is where a `fetch()` must replace a direct `state` mutation.

Rules for any code generator using this spec:
- Java backend: no `java.util` collections. Plain arrays + `int` counters only. Throw the named custom exception (all extend `UMRateException`).
- Persist every mutation through `FileHandler` (txt files in `data/`).
- Keep all identifiers (element ids, `data-*` attributes, `state` keys, routes, exception names) exactly as written here.

---

## 0. Global conventions

### 0.1 Routes (hash router, function `render(keepScroll)`)

| Hash | Page fn / bind fn | Guard | Notes |
|---|---|---|---|
| `#home` (default, also unknown hashes) | `pageHome` / `bindHome` | none | guest: cover `.wall` + `.fan.loop`; signed in: `welcomeBlock()` |
| `#cat-course` `#cat-cafe` `#cat-spot` `#cat-party` | `pageCat(cat)` / `bindCat` | `cat-party`: `locked('party')` → `lockedPage(route)` / `bindLocked` | |
| `#item-{ID}` | `pageItem(id)` / `bindItem` | party item + guest → `lockedPage`; unknown id → `notFound()` | |
| `#search` | `pageSearch` / `bindSearch` | none | |
| `#pick` | `pagePick` / `bindPick` | needLogin | |
| `#write-{ID}` | `pageWrite(id)` / `bindWrite(id)` | needLogin; unknown id → `notFound()` | |
| `#me` | `pageMe` / `bindMe` | needLogin | |
| `#suggest` | `pageSuggest` / `bindSuggest` | needLogin | |
| `#admin` | `pageAdmin` / `bindAdmin` | needLogin; `state.user.role !== 'admin'` → inline `UnauthorizedActionException` alert | |
| `#login` | `pageLogin` / `bindLogin` | none | |
| `#credits` | `pageCredits` | none | |

needLogin = `route === 'me' || 'admin' || 'pick' || 'suggest' || route.startsWith('write-')`.
On guard fail: `state.after = route; location.hash = 'login'; toast('Sign in first', <msg>, 'warn', 'NotLoggedInException')`.
On successful login: `location.hash = state.after || 'home'; state.after = null`.

`hashchange` side effects (in order): clear `state.draft` unless new hash starts `write-`; clear `state.sdraft` unless `suggest`/`login`; clear `state.addFrom` + `state.rejecting` unless `admin`; `state.pages = {}`; on entering a different `cat-*` reset `state.filter = null`; on `item-*` set `state.sort = 'helpful'` unless `state.keepSort`; `state.reporting = null`; `render()`.

### 0.2 Category keys

| Frontend `cat` | Java `category` (items.txt / Suggestion) | `CATS[cat].label` | `.one` | `.crit` (index 0..3) | `.counted` (indexes in overall score) | `.anon` |
|---|---|---|---|---|---|---|
| `course` | `COURSE` | Courses | Course | Difficulty, Workload, Usefulness, Teaching materials | `[2,3]` | false |
| `cafe` | `CAFE` | Food | Cafe | Taste, Price, Hygiene, Environment | `[0,1,2,3]` | false |
| `spot` | `STUDYSPOT` | Study spots | Study spot | Quietness, Seats, Sockets, WiFi | `[0,1,2,3]` | false |
| `party` | `PARTY` | Parties | Student party | Promises kept, Transparency, Activities, Responsiveness | `[0,1,2,3]` | true |

Course criteria 0 and 1 are "neutral": picked from words (`CATS.course.neutral`) but stored as 1..5 and excluded from the score.
ID prefixes: `C` course, `F` cafe, `S` spot, `P` party, 3-digit zero-padded (`C001`). Review id in frontend = `{itemId}-{index}` (`renumber()`); backend should use its own stable review ids.

### 0.3 Constants

```js
SEM = '2026/2027-S1'
MAX_PHOTO = 2 * 1024 * 1024            // bytes
BLOCK_WORDS = ['stupid','idiot','bodoh','sampah','trash','babi']   // offline BLOCK
FLAG_WORDS  = ['corrupt','liar','penipu','scam','rasuah']          // offline FLAG
PAGE = 8                               // feed page size
MAX_WAITING_SUGGESTIONS = 3
REPORT_REASONS = ['Insult or personal attack','Fake or spam review','Wrong place or course','Something else']
NOT_ADDED = ['Already listed','Not at UM','Not appropriate','Not enough detail']
STARWORD = ['Poor','Below average','Okay','Good','Excellent']
matric regex = /^[A-Z]\d{7}$/ (input is trimmed + uppercased first)
demo student = { matric:'U2102345', password:'demo1234', name:'Tan Mei Ling', role:'student' }
demo admin   = { matric:'A0000001', name:'Moderator', role:'admin' }   // no password check in prototype
```

### 0.4 `state` shape (frontend)

```ts
state = {
  user: null | { matric: string, name: string, role: 'student' | 'admin' },
  q: string,            // #search query
  filter: string|null,  // active filter label on a category page
  fac: string|null, dept: string|null, year: 0|1|2|3|4, cq: string, showAllFac?: boolean,   // course page
  pq: string,           // #pick query
  sort: 'helpful' | 'new', keepSort: boolean,
  draft: null | { id: ItemId, s: [n,n,n,n], text: string, photo: string|null /* key or dataURL */, errs: { stars?: true, text?: string, top?: {title,msg,exc} } },
  sdraft: null | { cat: Cat|null, name: string, details: string, errs: { cat?: string, name?: string, top?: {title, html, exc} } },
  after: string|null,   // route to return to after login
  voted: { [reviewId]: true },
  reported: { [reviewId]: true }, reporting: reviewId|null, repReason: string|null,
  helpAnim: null | { id, from, to, up }, pop: string|null,   // animation only
  items: Item[], mine: MyReview[], flagged: Flagged[], suggestions: Suggestion[],
  addFrom: suggestionId|null, rejecting: suggestionId|null, rejReason: string|null,
  pages: { [feedKey]: shownCount }
}
Item = { id, cat, name, photo?, facts: [label,value][], crit: [4 averages], dist: [n5★,n4★,n3★,n2★,n1★],
         summary: null | { pros: string[], cons: string[], verdict: string }, reviews: Review[],
         // course only: meta:[fac,dept,credits] → fac, dept ('ALL' | 'A;B'), credits, code, title
         // cafe: priceMax, aircon?, late?   spot: late?   party: trend: [semester, score][] }
Review = { id, who?, s: [4 ints 1..5], text, date, sem, photo?, helpful: int, me?: true }
Flagged = { id, item: ItemId, s, text, date, reason, photo?, who?, live?: reviewId /* set = student report of a public review */ }
Suggestion = { id: 'SG###', cat, name, details, by: matric[], status: 'WAITING'|'ADDED'|'REJECTED', date, item?: ItemId, reason?: string }
```

### 0.5 Toast contract

`toast(title, message, kind, exceptionName)`: kind `''` (ok, 2.8 s), `'warn'` (2.8 s), `'bad'` (4.5 s). If `exceptionName` is given it is shown in a `.exc` chip.
**Backend error responses must carry the exception class name** so the frontend can pass it as the 4th argument (see §3.0).

---

## 1. UI element and event table

Columns: Element | View | Trigger | Current frontend behaviour | Expected backend / AI action | UI update after response.

### 1.1 Chrome (`renderChrome(route)`, every view)

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `a.logo[href="#home"]` | all | click | navigate `#home` | none | — |
| `#nav a` (Home, Courses, Food, Study spots, Parties, Search) | all | click | navigate; `.navthumb` rubber animation; Parties shows `lockMark()` when `locked('party')` | none | `.on` on active link; `item-*`/`write-*` routes highlight their item's category |
| `#acts a.textbtn[href="#login"]` "Sign in" | guest | click | navigate `#login` | none | — |
| `#acts a.btn[href="#pick"]` "Rate something" | all | click | navigate `#pick` (guard → login) | none | — |
| `#acts a.pill[href="#admin"]` "Moderation" | admin | click | navigate `#admin` | none | — |
| `#ubtn` (initials) | signed in | click | toggle `.umenu.open`, `aria-expanded` | none | menu shows `state.user.name`, `matric` |
| `.umenu-pop a[href="#me"]` "Your reviews" | signed in | click | navigate, close menu | none | — |
| `.umenu-pop a[href="#admin"]` "Moderation desk" | admin | click | navigate, close menu | none | — |
| `#ulogout` "Log out" | signed in | click | `state.user = null`; toast `Logged out`; go `#home` | `POST /api/logout` (invalidate token) | chrome re-renders as guest; parties lock again |
| document | signed in | click outside `.umenu` / `keydown Escape` | close menu | none | — |
| footer `a[href="#credits"]` | all | click | navigate | none | — |

### 1.2 Home `#home`

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `.wall .fan.loop > a.fc` (≤12 cards) | guest | auto every 3500 ms | rotates; paused on hover/focus/drag/hidden tab/4 s after touch | data: current-semester VISIBLE reviews of non-locked items sorted by `helpful` desc; first pick one per category | — |
| `a.fc` (side card) | guest | click | `preventDefault`, bring to middle | none | — |
| `a.fc.mid` | guest | click | navigate `#item-{id}` | none | — |
| `.fan` | guest | pointerdown/move/up (drag >8px) | follows pointer, snaps to nearest | none | — |
| `.fan` | guest | wheel (horizontal) | ±1 card | none | — |
| `.fan` | guest | keydown ArrowLeft/ArrowRight | ±1 card | none | — |
| welcome `.wall.hi` line | signed in | render | student: count of own reviews + sum of their `helpful`; admin: `flagged.length` + WAITING suggestions | `GET /api/me/reviews`; admin: `GET /api/admin/flagged`, `GET /api/admin/suggestions` | — |
| `.wall.hi a[href="#pick"]` "Rate something" | signed in | click | navigate | none | — |
| `.wall.hi a[href="#me"]` "Your reviews (N)" | student | click | navigate | none | — |
| `.wall.hi a[href="#admin"]` "Moderation · N to check" | admin | click | navigate | none | — |
| `.wall.hi a[href="#cat-course"]` "Browse courses" | signed in | click | navigate | none | — |
| `.minis a.mini[href="#write-{id}"]` (≤4) | student | click | navigate to write | data: items the user has not reviewed, sorted by review count desc, one per category first | — |
| `.counter [data-count]` | all | in view | count-up animation | data: total ratings, item count | — |
| `.tall a.tc[href="#cat-{cat}"]` (4) | all | click | navigate | data: items per category sorted by overall desc (party: hidden for guest, shows "Sign in to see") | — |
| `catPills('home')` `a.pill` (All + 4) | all | click | navigate `#cat-{cat}` | none | — |
| `[data-feed="home"]` masonry | all | IntersectionObserver on `[data-sent="home"]` (rootMargin 100%) | append next 8 (`loadMore`) | `GET /api/reviews/latest?page={n}&size=8` (guests: exclude PARTY) | append cards; at end `p.feedend` "You've seen all N reviews." |
| `a.rv` (feed card) | all | click | navigate `#item-{id}` | none | — |
| `.cta a[href="#pick"]` "Rate something" (inserted at index 3) | all | click | navigate | none | — |

### 1.3 Category page `#cat-{cat}` (`pageCat` / `bindCat`)

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `button[data-fac]` (role=tab, "All faculties" = `""`) | course | click | `state.fac = value||null; state.dept = null` | items must expose `faculty` | tiles filtered; dept pills appear if faculty has departments |
| `button[data-morefac]` "+N more faculties" / "Show fewer" | course | click | toggle `state.showAllFac` | none | zero-count faculties shown/hidden |
| `button[data-dept]` ("" = All departments) | course, faculty selected | click | `state.dept` | items must expose `department` (`ALL` or `;`-joined) | filtered by `inDept()` |
| `button[data-year]` (0..4) | course | click | `state.year` | none (year = first digit of code) | filtered by `yearOf()` |
| `input#cq` | course | input | `state.cq`, case-insensitive substring on `name` | none (client-side) | re-render, focus kept |
| `button[data-f]` (per `CATS[cat].filters`) | all | click | toggle `state.filter` | none (client-side predicates) | filtered tiles |
| `a.tile[href="#item-{id}"]` | all | click | navigate | data: `GET /api/items?category=X&sort=rating` | — |
| `button[data-suggest="{cq}"][data-scat="course"]` | course, `cq` set, 0 results | click | `state.sdraft = {cat, name, details:'', errs:{}}`; `#suggest` | none | — |
| `button[data-clear]` "Clear filters" | 0 results | click | reset filter, dept, year, cq | none | — |
| `button[data-suggest=""][data-scat="{cat}"]` "Suggest a {one}" | 0 listings at all | click | open suggest form with cat preset | none | — |
| `[data-feed="cat-{cat}"]` | all | scroll | paging as §1.2 | `GET /api/reviews/latest?category=X&page=&size=8` (**not yet in ApiServer list; add or filter client-side**) | — |
| Locked page `a.btn[href="#login"][data-after="{route}"]` | guest on party | click | `state.after = route` (`bindLocked`) | party GET routes call `requireUser()` → 401 `NotLoggedInException` | after login return to route |
| Locked page `a.btn.line[href="#home"]` "Back home" | guest on party | click | navigate | none | — |

Filters (`label` → predicate): course `4 stars and up` overall≥4, `Lighter workload` crit[1]≤3.5, `Easier` crit[0]≤3; cafe `Highly rated` ≥3.8, `Under RM10` priceMax≤10, `Air-con` aircon, `Open late` late; spot `Very quiet` crit[0]≥4.3, `Plenty of sockets` crit[2]≥4, `Easy to get a seat` crit[1]≥3.8, `Open late` late; party `Improving` last trend > first, `Keeps promises` crit[0]≥3.5.

### 1.4 Item page `#item-{ID}` (`pageItem` / `bindItem`)

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| back pills `a[data-setfac][data-setdept]` | course item | click | global handler sets `state.fac/dept`, clears cq/filter/year | none | course page pre-filtered |
| `a.pill[href="#cat-{cat}"]` | other items | click | navigate | none | — |
| `.scorebox`, `.dist`, `.panel` By criterion | all | render | — | `GET /api/items/{id}` → `criteriaAvg[4]`, `avgScore`, `distribution[5]`, `reviewCount` | — |
| Score by semester `.trend` | party | render | — | **needs per-semester averages (not in ApiServer list)** | — |
| `a.btn[href="#write-{id}"]` "Write a review" / "Edit your review" | all | click | navigate (guard) | need "has current user reviewed this item" (party: this semester) | label switches |
| `section.ai` AI summary | reviewCount ≥ 3 and summary present | render; `h2[data-type]` types in | — | AI: `GET /api/items/{id}/summary` → `{pros, cons, verdict}`; `{error}` / null → **frontend still needs an "AI summary unavailable" state** | — |
| `button[data-sort="helpful"|"new"]` | all | click | `state.sort` | optional server sort | feed key `item-{id}-{sort}` re-created |
| `[data-feed="item-{id}-{sort}"]` | all | scroll | paging | `GET /api/items/{id}/reviews?page=&size=8` (VISIBLE only) | — |
| `button.helpful[data-help="{reviewId}"]` | all | click | guest → toast `Log in to vote` `warn` `NotLoggedInException`; else toggle `state.voted[id]`, `r.helpful ± 1`, roll animation | not voted: `POST /api/reviews/{id}/helpful`; voted: `DELETE` same → `{ok, helpful}`; double POST → `DuplicateVoteException` | `aria-pressed`, count = response `helpful` |
| `button.rep[data-report="{reviewId}"]` "Report" / "Reported" (hidden on own review `r.me`) | all | click | guest → `NotLoggedInException` warn; already → `DuplicateReportException` bad; else toggle `state.reporting` | none until send | `.repform` opens under the card |
| `button.pill[data-rr="{reason}"]` | report form | click | `state.repReason` | none | `aria-pressed` |
| `button[data-rsend="{reviewId}"]` "Send report" | report form | click | no reason → toast `Pick a reason` bad `InvalidInputException` ⚠; else push to `state.flagged` with `live: reviewId`, `state.reported[id] = true` | `POST /api/reviews/{id}/report {reason}` → `{ok}`; duplicate → `DuplicateReportException` | button text "Reported"; toast `Report sent` |
| `button[data-rcancel]` | report form | click | close form | none | — |
| empty state `a.btn[href="#write-{id}"]` "Write the first review" | 0 reviews | click | navigate | none | — |

### 1.5 Search `#search`

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `input#q` | all | input | `state.q = value.trim()`; match `nameOf(item) + facts values` for places, `nameOf + text` for reviews | `GET /api/search?q=` (guests: no PARTY; return hidden count) | re-render, focus kept |
| `button[data-q]` (WIX1002, KK12, nasi lemak, Library, Party B, sockets) | q empty | click | set q | as above | — |
| `.alert a.link[href="#login"][data-after="search"]` | guest, hidden party results >0 | click | `state.after='search'` | needs hidden count | — |
| `.suggestbar button[data-suggest="{q}"]` "Suggest it" | no place match but review matches | click | open suggest with name | none | — |
| empty `button[data-suggest="{q}"]` "Suggest “q”" | nothing matches | click | open suggest with name | none | — |
| empty `button[data-qclear]` "Clear search" | nothing matches | click | `state.q=''`, focus `#q` | none | — |
| `a.tile`, `a.rv` | results | click | navigate | none | — |

### 1.6 Pick `#pick`

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `input#pq` | signed in | input | `state.pq` substring on `nameOf` | none (or `GET /api/search`) | — |
| `a.tile[href="#write-{id}"]` grouped by category | signed in | click | navigate | all items | — |

### 1.7 Write `#write-{ID}` (`pageWrite` / `bindWrite`)

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `a.pill[href="#item-{id}"]` | all | click | navigate, draft discarded | none | — |
| `.alert` "You already reviewed this…" + `.exc` `DuplicateRatingException` | own review exists | render | form switches to edit | submit becomes `PUT` | button text "Save changes" |
| `.starpick button[data-c][data-v]` (role=radio) | non-neutral rows | click | `draft.s[c] = v`, pop animation | none | `.on`, `.word` = STARWORD |
| `.starpick button` | mouse | pointerenter / pointerleave | peek: lift, `.ptip` label | none | — |
| `.scalepick button.pill[data-c][data-v]` | course rows 0,1 | click | `draft.s[c] = v` | none | — |
| `textarea#wtext` (maxlength 600) | all | input | `#wcount` = `trim().length / 500`, `.bad` if >500 or 1..9 | none | — |
| `input#wphoto[type=file][accept="image/*"]` via `label[for=wphoto]` "Choose photo"/"Change photo" | non-party | change | type not `image/(jpeg|png|webp|gif)` → `InvalidImageException`; size > `MAX_PHOTO` → `PhotoTooLargeException`; else FileReader → `draft.photo = dataURL` | revalidate on submit (photoBase64) | preview in `.drop .slot` |
| `button#wnophoto` "Remove" | photo set | click | `draft.photo = null` | none | — |
| `form#wform` submit "Publish review" / "Save changes" | all | submit | see §2.3 validation chain | new: `POST /api/reviews`; edit: `PUT /api/reviews/{id}` | success → `#item-{id}` with `state.sort='new'` |
| `a.textbtn[href="#item-{id}"]` "Cancel" | all | click | navigate | none | — |
| `details.demo` | all | toggle | help text | none | — |

### 1.8 Me `#me`

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `a.btn[href="#pick"]`, `a.btn.line[href="#admin"]` (admin) | signed in | click | navigate | none | — |
| own review list | signed in | render | `reviews.filter(r => r.me)` | `GET /api/me/reviews` | — |
| `[data-row="{itemId}"] a[href="#write-{itemId}"]` "Edit" | each card | click | navigate | none | — |
| `button[data-del="{itemId}"]` "Delete" | each card | click | replace row with "Delete for good?" + `[data-yes]` + `[data-no]` | none | — |
| `[data-yes]` "Delete" | confirm | click | recompute `crit`, decrement `dist` bucket, remove review | `DELETE /api/reviews/{id}` (author or admin else `UnauthorizedActionException`; also remove its votes) | toast `Review deleted` |
| `[data-no]` "Keep" | confirm | click | re-render | none | — |
| empty `a.btn[href="#pick"]` "Rate your first place" | 0 reviews | click | navigate | none | — |
| `.sglist article.sg` (`sugRow(x,false)`) | has suggestions | render | status: `WAITING` "Waiting for a moderator" / `ADDED` link `#item-{x.item}` / `REJECTED` "Not added · {reason}" | `GET /api/me/suggestions` | — |
| `button[data-suggest=""]` "Suggest another" | has suggestions | click | open suggest | none | — |

### 1.9 Suggest `#suggest` (`pageSuggest` / `bindSuggest`)

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| global `[data-suggest]` (any view) | — | click | `state.sdraft = {cat: data-scat || (codeIn(name)?'course':null), name, details:'', errs:{}}`; `#suggest` (guard → login, draft kept) | none | — |
| "N left" text | signed in | render | `3 - waitingOf(matric).length` | `countWaiting(matric)` | — |
| `#sform button[data-scat]` (role=radio) | signed in | click | `d.cat`; label/placeholder from `SUGGEST_DETAIL[cat]` | none | — |
| `input#sname` (maxlength 80) | signed in | — | kept in `d.name` on every re-render | — | — |
| `input#sdet` (maxlength 200, optional) | signed in | — | `d.details` | — | — |
| `form#sform` submit "Send to the moderators" | signed in | submit | see §2.5 | `POST /api/suggestions {category, name, details}` → `{ok, id, supporters}` | success → `#me`; toast |
| `a.pill[href="#search"]` "← Search", `a.textbtn[href="#search"]` "Cancel" | signed in | click | navigate | none | — |

### 1.10 Admin `#admin` (`pageAdmin` / `bindAdmin`)

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| To check list (`state.flagged`, index `i`) | admin | render | note: `f.live` ? "Reported by a student: {reason} (still public)" : "Flagged by AI: {reason}" | `GET /api/admin/flagged` | — |
| `button[data-ok="{i}"]` "Approve" (AI flag) / "Keep" (report) | admin | click | flag: push into item reviews (VISIBLE); report: just remove from list | `POST /api/admin/flagged/{id} {action:"approve"}` | toast `Approved` / `Kept` |
| `button[data-rm="{i}"]` "Delete" | admin | click | flag: drop; report: remove live review | `POST /api/admin/flagged/{id} {action:"delete"}` | toast `Comment deleted` / `Review removed` |
| Suggestions `sugRow(x,true)`, sorted by `by.length` desc | admin | render | "Suggested by N students" | `GET /api/admin/suggestions` | — |
| `button[data-sadd="{sgId}"]` "Add" | admin | click | `state.addFrom = id`; scroll to `#listings`; focus `#aname` | none | `#acat` + `#aname` prefilled; alert with `[data-sfromx]` |
| `button[data-sfromx]` "Cancel" | addFrom set | click | `state.addFrom = null` | none | — |
| `button[data-sno="{sgId}"]` "Not added" | admin | click | toggle `state.rejecting` | none | `.sgno` reason panel |
| `button[data-snr="{reason}"]` | reason panel | click | `state.rejReason` | none | — |
| `button[data-snsend="{sgId}"]` "Confirm" | reason panel | click | no reason → `InvalidSuggestionException`; else `status='REJECTED'`, `reason` | `POST /api/admin/suggestions/{id} {action:"rejected", reason}` | toast `Marked as not added` |
| `button[data-sncancel]` "Cancel" | reason panel | click | close | none | — |
| `form#addform` (`select#acat`, `input#aname`) "Add listing" | admin | submit | empty name → `#anamef.err`, toast `InvalidInputException` ⚠; else new id `{prefix}{count+1:03}`, push item; if `addFrom` → suggestion `ADDED`, `item = id` | `POST /api/admin/items {category, name}` → `{ok, id}`; then `POST /api/admin/suggestions/{sgId} {action:"added", itemId}` | toast `Listing added`; row in `.tbl` |
| Listings `.tbl` | admin | render | ID, Name, Section, Ratings, Score | `GET /api/items` (all) | — |

### 1.11 Login `#login` (`pageLogin` / `bindLogin`)

| Element | View | Trigger | Current behaviour | Backend / AI | UI update |
|---|---|---|---|---|---|
| `#lflip .face.front` (role=button, tabindex 0) | all | click anywhere / keydown Enter or Space | `setSide(true)` spring flip; inner `a` are `tabIndex=-1` | none | `.flipped`; front `inert` |
| `.face.front` | mouse | pointerenter, rest 1400 ms | `.dwell` gold bar then flip; re-armed only after pointer leaves `#lflip` | none | — |
| `.face.back` | all | click anywhere | `setSide(false)` | none | — |
| `#flipback` "← Back to reviews" | back | click | flip back | none | — |
| `#lflip` | mouse | pointermove / pointerleave | tilt ±5°, lift 1.01, glare vars `--gx --gxb --gy` | none | — |
| page load | first visit | timer 900 ms | one nudge (`bindLogin.nudged`) | none | — |
| `input#matric` (`#mf`, `#mmsg`) | all | — | prefilled `U2102345` | — | — |
| `input#pw` (`#pf`, `#pmsg`) | all | — | prefilled `demo1234` | — | — |
| `form#lform` submit "Sign in" | all | submit | see §2.1 | `POST /api/login {matricNo, password}` → `{token, name, role}` | toast `Welcome back`; go `state.after || 'home'` |
| `button#asadmin` "Sign in as moderator (demo)" | all | click | `go({matric:'A0000001', name:'Moderator', role:'admin'})` | real build: same `POST /api/login` with an ADMIN account | — |

### 1.12 Other

| Element | View | Trigger | Behaviour |
|---|---|---|---|
| `#credits a.row[target=_blank]` | credits | click | opens Wikimedia source |
| `img` failure | any | error | `imgFail()`: item photo → `visual(it)` block; review photo → removed |
| `#toasts` | any | — | single toast, auto-clear |

---

## 2. State machines

### 2.1 Auth

```
GUEST --submit #lform--> validate
  validate: !/^[A-Z]\d{7}$/        -> GUEST  [#mf.err, #mmsg, toast bad InvalidMatricException]
  validate: wrong matric/password  -> GUEST  [#pf.err, #pmsg, toast bad InvalidLoginException]
  validate: ok                     -> STUDENT | ADMIN  [state.user set, toast 'Welcome back', hash = after||home]
GUEST --#asadmin--> ADMIN
STUDENT|ADMIN --#ulogout--> GUEST [toast 'Logged out', hash = home]
GUEST --needLogin route--> GUEST@#login [state.after = route, toast warn NotLoggedInException]
Backend: token from POST /api/login sent as header "Authorization: <token>"; missing/invalid -> 401 NotLoggedInException.
```

### 2.2 Party visibility (R16)

```
locked(cat) = cat === 'party' && !state.user
GUEST:  #cat-party, #item-P*  -> lockedPage (shows NotLoggedInException chip)
        nav/catPills/sectionCard show lock icon; home fan, feeds, search exclude party (search shows hidden count)
SIGNED_IN: full access; party reviews display 'Anonymous'; photos disabled for party
```

### 2.3 Review submit (`form#wform`), checks in this exact order

```
1. any draft.s[i] not in 1..5           -> errs.stars        toast bad InvalidRatingException     STOP
2. text.trim().length < 10 or > 500     -> errs.text         toast bad InvalidCommentException    STOP
3. contains BLOCK_WORDS (AI: BLOCK)     -> errs.top          toast bad InappropriateCommentException  STOP (nothing saved)
4. contains FLAG_WORDS  (AI: FLAG)      -> saved as FLAGGED (state.flagged.unshift), hash=item, toast warn 'Sent for review'
5. else if own review exists            -> UPDATE (crit recalculated), toast 'Saved'
   else                                 -> CREATE VISIBLE (crit, dist, reviews, mine updated), toast 'Published'
   then state.sort='new', keepSort=true, hash = item-{id}
Photo checks happen on file change (InvalidImageException, PhotoTooLargeException); backend re-checks on submit.
Backend order (ReviewManager.addReview): checkCanRate (DuplicateRatingException, party per semester) -> comment 10..500 -> photo -> ai.moderate -> new Review (stars) -> array add (StorageFullException) -> FileHandler save.
```

Review status lifecycle:

```
(new) --moderate OK--> VISIBLE
(new) --moderate FLAG--> FLAGGED --admin approve--> VISIBLE
                         FLAGGED --admin delete--> (removed)
(new) --moderate BLOCK--> (rejected, InappropriateCommentException, not stored)
VISIBLE --author edit--> re-moderated (same chain)
VISIBLE --author/admin delete--> (removed, votes removed)
VISIBLE --student report--> VISIBLE + REPORTED entry in flagged list
           REPORTED --admin approve ("Keep")--> VISIBLE (entry removed)
           REPORTED --admin delete--> (removed)
```

### 2.4 Report form

```
CLOSED --[data-report] click--> guest? toast NotLoggedInException : reported? toast DuplicateReportException : OPEN(reporting=id, repReason=null)
OPEN --[data-rr]--> OPEN(repReason)
OPEN --[data-rcancel] or same [data-report]--> CLOSED
OPEN --[data-rsend] no reason--> OPEN + toast bad InvalidInputException
OPEN --[data-rsend] reason--> CLOSED + reported[id]=true + flagged entry {live:id}
```

### 2.5 Suggestion

```
Form submit checks, in order:
 1. !d.cat                                         -> errs.cat  InvalidSuggestionException
 2. name (trimmed, spaces collapsed) not 2..80     -> errs.name InvalidSuggestionException
 3. matches a listed item (norm(nameOf)|norm(titleOf)|course code) -> errs.top DuplicateSuggestionException (link to item)
 4. same WAITING suggestion (same cat, same norm name or code) already has my matric in by[] -> DuplicateSuggestionException
 5. waitingOf(me).length >= 3                       -> errs.top TooManySuggestionsException
 6. same WAITING suggestion by others              -> by.push(me), toast 'Added your name to it'
 7. else                                           -> new {id:'SG###', status:'WAITING', by:[me]}, toast 'Sent to the moderators'
 then hash = me
Lifecycle: WAITING --admin Add + Add listing--> ADDED(item=newId)
           WAITING --admin Not added + reason--> REJECTED(reason)
```

### 2.6 Delete own review (`#me`)

```
IDLE --[data-del]--> CONFIRM ("Delete for good?")
CONFIRM --[data-no]--> IDLE
CONFIRM --[data-yes]--> DELETED (crit/dist recalculated, toast 'Review deleted')
```

### 2.7 Error / retry

All validation failures keep the user's input (`state.draft`, `state.sdraft`, login fields) and re-render with field-level `.err` + `.msg` and a toast. Retry = fix and submit again. No automatic retry. Network failures are not handled yet: **wrap every fetch; on failure toast bad with the response's exception name, keep the draft**.

---

## 3. API contracts

### 3.0 Common

- Base: same origin, prefix `/api/`. JSON bodies, UTF-8.
- Auth header: `Authorization: <token>` (from login).
- Error response (current `JsonUtil.error`): `{"error": "<message>"}` with HTTP status `e.getHttpStatus()`.
- **Recommended extension** (the frontend toast needs the class name): `{"error": "<message>", "exception": "<SimpleClassName>"}`.

| Exception | HTTP | Default message (Java) | Frontend trigger point |
|---|---|---|---|
| `NotLoggedInException` | 401 | Please log in first | guard redirect; Helpful/Report as guest; locked party page |
| `UnauthorizedActionException` | 403 | No permission | `#admin` as student; delete someone else's review |
| `ItemNotFoundException` | 404 | Item not found | `notFound()` for unknown `#item-`/`#write-` id |
| `InvalidMatricException` | 400 | Invalid matric no., e.g. U2102345 | login regex |
| `InvalidLoginException` | 400 | Wrong matric no. or password | login |
| `DuplicateUserException` | 400 | This matric no. is already registered | **no register UI** |
| `InvalidRatingException` | 400 | Please give 1-5 stars for each criterion | write step 1 |
| `InvalidCommentException` | 400 | Comment must be 10-500 characters | write step 2 |
| `InappropriateCommentException` | 400 | Inappropriate content, please edit: {reason} | write step 3 (AI BLOCK) |
| `DuplicateRatingException` | 400 | You already rated this; edit it in My Reviews | write page edit-mode alert; backend on second POST |
| `InvalidImageException` | 400 | Choose a JPG or PNG photo | photo change (frontend also allows webp/gif ⚠) |
| `PhotoTooLargeException` | 400 | Photo too large, the limit is 2 MB | photo change |
| `DuplicateVoteException` | 400 | You already marked this review as helpful | backend only (frontend toggles) |
| `DuplicateReportException` | 400 | You already reported this review | Report on reported review |
| `InvalidSuggestionException` | 400 | Pick a section and write a name of 2 to 80 characters | suggest steps 1–2; admin reject without reason |
| `DuplicateSuggestionException` | 400 | This is already listed, or you already suggested it | suggest steps 3–4 |
| `TooManySuggestionsException` | 400 | You have 3 suggestions waiting… | suggest step 5 |
| `StorageFullException` | 400 | Storage full | any add when the array is full (no GUI trigger) |
| `DataFileException` | 400 | {file} line {n}: {problem} | startup load (no GUI trigger) |
| `InvalidInputException` ⚠ | — | **does not exist in Java** | report without reason; admin add listing without name |

### 3.1 Endpoints (from ApiServer) mapped to frontend fields

```jsonc
// POST /api/login
{ "matricNo": "U2102345", "password": "demo1234" }
→ 200 { "token": "…", "name": "Tan Mei Ling", "role": "STUDENT" | "ADMIN" }
// frontend: state.user = { matric: matricNo, name, role: role.toLowerCase() === 'admin' ? 'admin' : 'student' }

// POST /api/logout                → { "ok": true }
// POST /api/register { matricNo, name, password } → { "ok": true }   (no UI yet)

// GET /api/items?category=CAFE&sort=rating   (category: COURSE|CAFE|STUDYSPOT|PARTY; PARTY needs auth)
→ [ { "id": "F001", "name": "Cafe Siswa FSKTM", "avgScore": 3.9, "reviewCount": 54 } ]
// frontend tile also uses: photo, facts, crit[4], dist[5], course: faculty, department, credits; cafe: priceMax, aircon, late; spot: late
// → either extend this response or call GET /api/items/{id} per tile

// GET /api/search?q=kk12          → same shape as /api/items (+ recommended "hiddenPartyResults": n for guests)

// GET /api/items/{id}             (PARTY needs auth)
→ { "id", "name", "category", "criteria": [4 labels], "criteriaAvg": [4], "avgScore", "distribution": [5 /*index0 = 5★*/], "reviewCount" }
// frontend: crit = criteriaAvg, dist = distribution, count = reviewCount

// GET /api/items/{id}/reviews?page=1&size=8   (VISIBLE only; PARTY needs auth)
→ { "reviews": [ { "id", "reviewer", "scores": [4], "comment", "date", "helpful" } ], "total": n }
// frontend Review: who=reviewer ("Anonymous" for PARTY), s=scores, text=comment, helpful; also needs sem, photo?, me (reviewer is current user), voted (current user voted)

// GET /api/items/{id}/summary     (AI)
→ { "pros": ["…"], "cons": ["…"], "verdict": "…" }   or   { "error": "AI summary unavailable" }
// shown only when reviewCount >= 3; cached by FileHandler until review count changes

// POST /api/reviews               { "itemId", "scores": [4 ints 1..5], "comment", "photo"?: "<base64 dataURL>" }
→ { "ok": true, "status": "VISIBLE" | "FLAGGED" }
// VISIBLE → toast 'Published'; FLAGGED → toast warn 'Sent for review'; errors per §3.0

// PUT /api/reviews/{id}           { "scores": [4], "comment" }  → { "ok": true }   (re-moderated; photo field should be added for edit)
// DELETE /api/reviews/{id}        → { "ok": true }
// POST /api/reviews/{id}/helpful  → { "ok": true, "helpful": n }
// DELETE /api/reviews/{id}/helpful → { "ok": true, "helpful": n }
// POST /api/reviews/{id}/report   { "reason": one of REPORT_REASONS } → { "ok": true }
// GET /api/me/reviews             → [ Review + itemId ]
// GET /api/photos/{reviewId}      → { "photo": "<base64>" }
// GET /api/reviews/latest?page=1&size=8 → { "reviews": [ Review + itemId ], "total" }   (guests: exclude PARTY)

// GET /api/admin/flagged          (ADMIN)
→ [ { "id", "itemId", "scores", "comment", "date", "reason", "source": "AI" | "REPORT" } ]   // source → frontend f.live
// POST /api/admin/flagged/{id}    { "action": "approve" | "delete" } → { "ok": true }

// POST /api/admin/items           { "category", "name" } → { "ok": true, "id": "F005" }
// PUT / DELETE /api/admin/items/{id}  → { "ok": true }   (no UI yet)

// POST /api/suggestions           { "category", "name", "details" } → { "ok": true, "id": "SG004", "supporters": n }
//   supporters > 1 → toast 'Added your name to it'
// GET /api/me/suggestions         → [ { "id", "category", "name", "status", "itemId", "reason", "date" } ]
// GET /api/admin/suggestions      → WAITING only, most supporters first: + "supporters": n, "details"
// POST /api/admin/suggestions/{id} { "action": "added", "itemId" } | { "action": "rejected", "reason": one of NOT_ADDED } → { "ok": true }
```

### 3.2 AI contract (`AIService`)

```
moderate(comment, category) -> "OK" | "FLAG: <reason>" | throws InappropriateCommentException(reason)
  category "PARTY": stricter prompt (performance criticism allowed, personal attacks not)
  offline (no key): BLOCK if comment contains a banned word, else OK   (frontend demo also FLAGs FLAG_WORDS)
  FLAG reason is shown to the admin as "Flagged by AI: <reason>"
  BLOCK reason is shown in the write form .alert.bad
summarise(item, averages[4], reviews[]) -> String[3] {pros, cons, verdict} | null
  only when VISIBLE reviews >= 3; prompt asks for "PROS: … / CONS: … / VERDICT: …"
  null -> API returns {"error":"AI summary unavailable"}
Key: env var or apikey.txt outside data/; never committed.
```

---

## 4. Validation and exception trigger checklist

| # | Where (element) | Condition | Frontend output | Java exception to throw |
|---|---|---|---|---|
| 1 | router | guest opens `#me` `#admin` `#pick` `#suggest` `#write-*` | redirect `#login`, toast warn | `NotLoggedInException` |
| 2 | router | guest opens `#cat-party` / `#item-P*` | `lockedPage` | `NotLoggedInException` (401 on party GETs) |
| 3 | `[data-help]` | guest | toast warn | `NotLoggedInException` |
| 4 | `[data-report]` | guest | toast warn | `NotLoggedInException` |
| 5 | `[data-report]` | already reported | toast bad | `DuplicateReportException` |
| 6 | `[data-rsend]` | no reason | toast bad | `InvalidInputException` ⚠ (missing in Java) |
| 7 | `#lform` | matric fails regex | `#mf.err` + toast | `InvalidMatricException` |
| 8 | `#lform` | wrong credentials | `#pf.err` + toast | `InvalidLoginException` |
| 9 | `#wform` | a row not rated | `.rrow.err` + toast | `InvalidRatingException` |
| 10 | `#wform` | comment length | `.field.err` + toast | `InvalidCommentException` |
| 11 | `#wform` | BLOCK word / AI BLOCK | `.alert.bad` + toast | `InappropriateCommentException` |
| 12 | `#wform` | FLAG word / AI FLAG | saved FLAGGED, toast warn | none (status FLAGGED) |
| 13 | `#write-*` | own review exists | edit-mode alert | `DuplicateRatingException` on second POST |
| 14 | `#wphoto` | not image | toast bad | `InvalidImageException` |
| 15 | `#wphoto` | > 2 MB | toast bad | `PhotoTooLargeException` |
| 16 | `#sform` | no section / bad name length | field error + toast | `InvalidSuggestionException` |
| 17 | `#sform` | already listed / already suggested by me | `.alert.bad` + toast | `DuplicateSuggestionException` |
| 18 | `#sform` | 3 waiting | `.alert.bad` + toast | `TooManySuggestionsException` |
| 19 | `[data-snsend]` | no reason | toast bad | `InvalidSuggestionException` |
| 20 | `#addform` | empty name | `#anamef.err` + toast | `InvalidInputException` ⚠ |
| 21 | `#admin` | role ≠ admin | inline alert | `UnauthorizedActionException` |
| 22 | `#item-*` / `#write-*` | unknown id | `notFound()` | `ItemNotFoundException` |
| 23 | `[data-yes]` delete | not author / not admin | (not reachable in UI) | `UnauthorizedActionException` |
| 24 | helpful POST twice | already voted | (UI toggles) | `DuplicateVoteException` |
| 25 | register | matric exists | **no UI** | `DuplicateUserException` |
| 26 | any array add | array full | none | `StorageFullException` |
| 27 | startup | bad txt line | none | `DataFileException` |

### Empty states (`emptyState(art, title, text, actions)`)

| View | Condition | Title | Actions |
|---|---|---|---|
| cat (course) | `cq` set, 0 tiles | No course matches “{cq}”. | `[data-suggest][data-scat=course]`, `[data-clear]` |
| cat | filters set, 0 tiles | Nothing in {where} matches those filters. | `[data-clear]` |
| cat | 0 listings | No listings in {where} yet. | `[data-suggest=""][data-scat={cat}]` |
| item | 0 reviews | No one has rated this yet. | `a[href=#write-{id}]` |
| search | 0 places and 0 reviews | “{q}” is not on UM-Rate yet. | `[data-suggest={q}]`, `[data-qclear]` |
| me | 0 reviews | Your reviews will show up here. | `a[href=#pick]` |
| admin flagged | 0 | All clear. | — |
| admin suggestions | 0 | No suggestions waiting. | — |

### Known gaps to resolve before integration

1. `InvalidInputException` is used by the frontend but missing in Java.
2. No register UI (`POST /api/register`, `DuplicateUserException` untestable from GUI).
3. Moderator demo login bypasses the password.
4. Category key mapping `course|cafe|spot|party` ↔ `COURSE|CAFE|STUDYSPOT|PARTY`.
5. Date format: frontend "26 Nov 2026", txt "2026-11-27".
6. Accepted photo types differ (frontend jpeg/png/webp/gif, Java message JPG/PNG).
7. No admin edit/delete listing UI although the API exists.
8. No "AI summary unavailable" state in the frontend.
9. Party per-semester trend and per-category latest feed are not in the ApiServer route list.
10. Error JSON lacks the exception class name the toast displays.
