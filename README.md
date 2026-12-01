# Smart Recipe AR

**An Augmented Reality-Based Vegetable Recognition and Recipe Recommendation System**

A complete Java web application (college-level project): scan the vegetables you have,
get dish recommendations ranked by how many required vegetables you already own, and cook
along an interactive camera view (AR-style overlay) that shows **what you have** vs.
**what you still need**, plus step-by-step cooking instructions with timers.

---

## 1. Features

| Area | What it does |
|---|---|
| Vegetable scanning | Live camera view (WebRTC `getUserMedia`) with **two pretrained recognition models running in the browser** — COCO-SSD (object detection) + MobileNet (ImageNet classifier) — plus an optional **Deep AI Scan** (CLIP zero-shot) that recognizes all 10 supported vegetables; capture-and-analyze with backend color-heuristic fallback; a manual selection grid that always works |
| Recipe matching | Java matching service: compares required (non-optional) vegetables with your list, computes match %, lists missing vegetables and additional ingredients, ranks recipes, understands regional aliases (aloo → potato, pyaz → onion, baingan → brinjal, ...) |
| Recommendations | Recipe cards with match %, matching / missing / additional ingredient chips, time and difficulty |
| AR cooking | Camera stays visible behind virtual overlays (screen-overlay AR — honest, not spatially tracked). Three activity modes: **Cards** (tap to mark added), **Ingredient Hunt** (guided camera game — the AI auto-verifies each vegetable you show, confetti celebration on completion), **3D Holograms** (draggable Three.js carousel, tap a hologram to mark it). Live detection labels appear on recognized objects |
| Cooking mode | Step-by-step instructions with Previous/Next, per-step countdown timer with beep, animated progress ring, progress bar |
| Database | MySQL with 5 relational tables (users, recipes, ingredients, recipe_ingredients, cooking_steps); 23 recipes + 43 ingredients auto-seeded on first run |
| APIs | Full REST API (list below) with validation, proper status codes and JSON error handling |

### Honest limitations (by design, documented for the viva/report)

- **AR mode** is *camera-backed overlay AR*: the camera feed stays visible and virtual cards/labels
  are anchored to the screen or to detected object boxes. It does **not** claim to place objects
  on real-world surfaces (no spatial tracking).
- **Recognition** uses three on-device mechanisms, all pretrained (nothing was trained by this
  project) and all verified by the user:
  1. COCO-SSD object detection (TensorFlow.js) → **Carrot** (and broccoli → Cauliflower hint).
  2. MobileNet ImageNet classifier (TensorFlow.js) → **Cauliflower, Cabbage, Cucumber, Capsicum**
     (genuine ImageNet classes), plus weaker visual hints (zucchini → Cucumber, orange → Tomato,
     lemon → Lemon).
  3. Optional **Deep AI Scan** — CLIP zero-shot classification (`Xenova/clip-vit-base-patch32`
     via transformers.js, ~90 MB one-time download, cached by the browser) → recognizes **all 10
     supported vegetables including Tomato, Onion, Potato, Brinjal and Beans**. Runs only when
     you press the button; needs internet for the first download.
  4. A backend **color-heuristic** engine remains as the offline fallback for captured photos —
     low-confidence guesses shown for manual confirmation.
  The recognition service stays modular: see §8 to plug in a properly trained vegetable model.

---

## 2. Technology Stack

- **Backend:** Java 17+, Spring Boot 3.5 (Web MVC, Data JPA, Validation), Maven
- **Database:** MySQL 8 (default profile) · H2 in-memory (demo profile, zero install)
- **Frontend:** HTML5, CSS3, JavaScript, Bootstrap 5, TensorFlow.js + COCO-SSD + MobileNet, transformers.js (optional CLIP deep scan), Three.js
- **AR:** camera overlays over WebRTC video + Three.js 3D layer (ambient orbit + interactive hologram carousel)

## 3. Project Structure

```
src/main/java/com/smartrecipe/
├── SmartRecipeApplication.java
├── config/      DataSeeder (23 recipes, 42 ingredients)
├── controller/  Recipe, Ingredient, Recognition, User, Health controllers
├── dto/         Request/response records
├── exception/   NotFoundException, GlobalExceptionHandler, ...
├── model/       User, Recipe, Ingredient, RecipeIngredient, CookingStep
├── repository/  Spring Data JPA repositories
└── service/     RecipeMatchService, RecipeService, RecognitionService,
                 UserService, recognition/RecognitionEngine (+ color heuristic)

src/main/resources/
├── application.properties          (common config, MySQL is the default profile)
├── application-mysql.properties    (MySQL connection settings)
├── application-h2.properties       (demo profile without MySQL)
├── db/schema.sql                   (canonical MySQL DDL, optional manual setup)
├── db/data.sql                     (sample data dump)
└── static/
    ├── index.html  scanner.html  ingredients.html  recipes.html
    ├── recipe-details.html  ar-cooking.html  about.html
    ├── css/style.css
    ├── js/  app.js scanner.js ingredients.js recipes.js
    │        recipe-details.js ar-cooking.js home.js
    ├── images/  models/
    └── ...
```

---

## 4. How to Run (beginner-friendly)

### Option A — quickest start, no MySQL install (H2 demo profile)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Open **http://localhost:8080** — done. Data lives in memory and is re-seeded on every start.

### Option B — full setup with MySQL (recommended for the final demo)

1. Install MySQL 8 (or use the portable copy described in §9) and make sure the service is running.
2. Edit `src/main/resources/application-mysql.properties` and set your username/password:

   ```properties
   spring.datasource.username=root
   spring.datasource.password=your_password
   ```

3. Run:

   ```bash
   mvn spring-boot:run
   ```

   The database `smart_recipe_db` is created automatically, tables are created by Hibernate,
   and 23 recipes + 43 ingredients are seeded on the first run.

4. Open **http://localhost:8080**

> If you prefer creating the schema by hand, run `src/main/resources/db/schema.sql` in MySQL
> Workbench first — the app will still seed the data automatically.

### Using the portable toolchain on THIS machine (already installed)

Java/Maven were installed as portable copies in `C:\Users\VIJAY\devtools`. In **Git Bash**:

```bash
export JAVA_HOME="/c/Users/VIJAY/devtools/jdk21"
export PATH="$JAVA_HOME/bin:/c/Users/VIJAY/devtools/maven/bin:$PATH"
cd "/c/Users/VIJAY/OneDrive/Desktop/Smart Recipe AR"
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

In **PowerShell**:

```powershell
$env:JAVA_HOME = "C:\Users\VIJAY\devtools\jdk21"
$env:Path = "$env:JAVA_HOME\bin;C:\Users\VIJAY\devtools\maven\bin;$env:Path"
cd "C:\Users\VIJAY\OneDrive\Desktop\Smart Recipe AR"
mvn spring-boot:run "-Dspring-boot.run.profiles=h2"
```

To build a runnable jar: `mvn -DskipTests package`, then
`java -jar target/smart-recipe-ar-1.0.0.jar --spring.profiles.active=h2`

### Camera notes (important)

- `getUserMedia` only works from **http://localhost** or **HTTPS**.
  Open `http://localhost:8080` on the same PC — that always works.
  Testing from a phone over Wi-Fi (`http://192.168.x.x:8080`) will NOT allow camera access
  (insecure context); use manual selection there, or expose HTTPS via a tunnel.
- If permission is denied, the app shows a friendly message and manual selection keeps working.

---

## 5. The User Journey (what to click)

1. **Home** (`/`) → *Start Scanning*
2. **Scanner** → *Start Camera* → point at a vegetable (a green box appears for recognized items),
   or use *Capture & Analyze*, the **Deep AI Scan** button (all 10 vegetables, first press
   downloads the CLIP model once), or just tap vegetables in the **Manual Selection** grid → *Continue*
3. **My Ingredients** → fix quantities, add/remove items → *Find Recipes*
4. **Recommendations** → cards sorted by match % with matching/missing/additional chips → *View Recipe*
5. **Recipe Details** → quantities, what you have vs. what to buy, instructions → *Start AR Cooking*
6. **AR Cooking** → three tabs at the bottom-left:
   - **Cards** — camera background + virtual cards (Available / Need to Add / Optional);
     tap cards to mark them added until progress is 100% → *Start Cooking*.
   - **Ingredient Hunt** — a guided game: hold each required ingredient inside the on-screen
     frame; the AI verifies vegetables automatically (CLIP deep verification downloads ~90 MB
     once), pantry items are confirmed with *Mark as found*. A celebration screen appears
     when everything is collected.
   - **3D Holograms** — a draggable carousel of floating ingredient holograms; drag to rotate,
     tap a hologram to mark it added.
7. **Cooking mode** → step-by-step instructions with a countdown timer and animated progress ring.

---

## 6. REST API

| Method & path | Purpose |
|---|---|
| `GET /api/recipes` | All recipes (with required vegetables) |
| `GET /api/recipes/{id}` | One recipe with ingredients + steps |
| `POST /api/recipes/recommend` | Body `{"ingredients":["tomato","onion","potato"],"minMatchPercent":0}` → ranked matches |
| `POST /api/ingredients/recognize` | multipart field `image` → color-heuristic guesses |
| `GET /api/ingredients` | All supported ingredients (`?category=VEGETABLE` to filter) |
| `GET /api/recipes/{id}/ingredients` | Ingredients + quantities + optional flags |
| `GET /api/recipes/{id}/steps` | Cooking instructions with durations |
| `GET /api/health` | App + database status |
| `POST /api/users/register` / `POST /api/users/login` | Demo-only accounts (SHA-256, not production auth) |

Example calls (Git Bash):

```bash
curl -s http://localhost:8080/api/health
curl -s http://localhost:8080/api/recipes | head -c 600
curl -s -X POST http://localhost:8080/api/recipes/recommend \
  -H "Content-Type: application/json" \
  -d '{"ingredients":["tomato","onion","potato"]}'
curl -s -X POST http://localhost:8080/api/ingredients/recognize \
  -F "image=@some_photo.jpg"
```

Error handling: 400 for invalid input, 404 for unknown ids, 413 for images > 10 MB,
503 if the database is unreachable, all with a JSON body `{status, error, message, timestamp}`.

---

## 7. Testing

### Automated tests (JUnit 5)

```bash
mvn test
```

The tests run against the H2 profile — no MySQL needed. Included:

| Test class | What it checks |
|---|---|
| `RecipeMatchServiceTest` | match % math, optional-ingredient rule, additional-ingredient rule, ranking, aliases |
| `SmartRecipeApplicationTests` | Spring context boots on H2; seeder created ≥20 recipes + 43 ingredients |
| `RecipeApiTest` | full API smoke tests: recommendations order, synonyms, 404/400 handling, category filter |

### Manual test cases (for the report/viva)

| # | Scenario | Steps | Expected result |
|---|---|---|---|
| 1 | Home loads | Open http://localhost:8080 | Hero + How It Works + vegetable chips render |
| 2 | Camera works | Scanner → Start Camera → allow | Video shows, scan line animates |
| 3 | Camera denied | Deny permission | Friendly warning shown; manual grid still works |
| 4 | Manual selection | Tap Tomato, Onion, Potato | Chips appear in Detected list; navbar badge = 3 |
| 5 | Duplicate guard | Tap Tomato again | Removes it (toggle) |
| 6 | Recommendation | 3 ingredients → Find Recipes | Potato Tomato Curry first with 100%, Missing = none |
| 7 | Synonyms | Enter "aloo" via API (§6 curl) | Aloo recipes match as potato |
| 8 | Missing ingredients | Only Tomato selected | Recipes show missing chips + match % drops |
| 9 | Recipe details | View Recipe | Quantities + Available/Need-to-add badges + steps |
| 10 | AR overlay | Start AR Cooking | Camera visible behind cards; banner explains overlay mode |
| 11 | AR progress | Tap every "Need to Add" card | Progress reaches 100%, Start Cooking enables |
| 12 | Cooking mode | Start Cooking → Next | Steps advance, timer counts down, beep at 0, progress ring depletes |
| 13 | Unknown recipe | /recipe-details.html?id=99999 | Friendly error panel |
| 14 | API 404 | curl /api/recipes/99999 | JSON error, HTTP 404 |
| 15 | DB down | Stop MySQL, call an API | JSON 503 with clear message (app must be restarted to recover) |
| 16 | Deep AI Scan | Scanner → Start Camera → Deep AI Scan with a vegetable filling the frame | First press downloads CLIP (~90 MB, shows progress), then top result added with confidence % and result bars |
| 17 | Live recognition | Start Camera, show cauliflower / capsicum / cucumber | Recognized within ~2-4 s and added with a "please verify" toast |
| 18 | Ingredient Hunt | AR Cooking → Ingredient Hunt tab | Reticle appears; showing a required vegetable inside the frame auto-verifies it; pantry items via "Mark as found"; celebration + confetti at 100% |
| 19 | 3D Holograms | AR Cooking → 3D Holograms tab | Hologram carousel renders; drag rotates it; tapping a hologram toggles its card state |

---

## 8. Swapping in a Trained Recognition Model (future work)

The current engines are honest pretrained placeholders (see §1). CLIP already covers all 10
supported vegetables zero-shot, but a purpose-trained classifier will be faster and more
accurate. To use one:

**Option 1 — browser side (TensorFlow.js):** train a MobileNet-based classifier (e.g. with
Teachable Machine on ~200 photos per vegetable), export `model.json` + weights into
`src/main/resources/static/models/`, load it in `scanner.js` instead of COCO-SSD
(`tf.loadLayersModel('/models/vegetable-model/model.json')`) and map class indices to
ingredient names via `GET /api/ingredients?category=VEGETABLE`.

**Option 2 — backend side:** implement `com.smartrecipe.service.recognition.RecognitionEngine`
with a TF/ONNX runtime inference call, annotate it `@Primary` — `RecognitionService`
and the `POST /api/ingredients/recognize` endpoint pick it up with no other changes.

**Training outline:** collect ≥200 images/vegetable (the 10 supported ones), augment
(rotation/brightness), fine-tune MobileNetV2 for 10 epochs, export, evaluate ≥85% validation
accuracy, then integrate per Option 1/2. Until that model file exists and is wired in, the UI
correctly describes recognition as heuristic/manual — it does not claim trained-model accuracy.

## 9. Portable MySQL (used on this machine)

A portable MySQL zip can live in `C:\Users\VIJAY\devtools\mysql` with its own data folder:

```bash
cd /c/Users/VIJAY/devtools/mysql
./bin/mysqld --initialize-insecure --datadir=./data --console     # one-time
./bin/mysqld --datadir=./data --port=3306 --console               # start server
./bin/mysql -u root --skip-password -e "ALTER USER 'root'@'localhost' IDENTIFIED BY 'root';"
```

Then run the app with the default (mysql) profile. See `application-mysql.properties` for
credentials (default seeded: root/root).

---

## 10. Deploy to the Internet (Render, free tier)

The repo contains everything needed for a one-click cloud deploy:
`Dockerfile` (multi-stage Maven + JDK 21 build) and `render.yaml` (Render Blueprint).

1. Push this repo to GitHub (already done: `github.com/vk049695-hub/Smart-Recipe-AR`).
2. Go to <https://render.com> → sign in **with GitHub** (free account).
3. **New +** → **Blueprint** → select the `Smart-Recipe-AR` repository → **Apply**.
   (Or: **New +** → **Web Service** → pick the repo → Runtime *Docker* → Create.)
4. Render builds the Docker image and starts the app with the `h2` profile
   (`render.yaml` sets `SPRING_PROFILES_ACTIVE=h2`), then gives you a public
   HTTPS URL like `https://smart-recipe-ar.onrender.com` — camera scanning works
   there because the site is HTTPS.

Free-tier notes:

- The instance **sleeps after ~15 minutes of inactivity**; the first request after
  a sleep takes ~1 minute to cold-start.
- The `h2` profile keeps the demo self-contained: recipes/ingredients **reseed
  automatically on every restart**, but registered users and any data added at
  runtime are not persisted. For real persistence attach an external MySQL
  (e.g. Aiven free tier) and set `SPRING_PROFILES_ACTIVE=mysql` plus
  `SPRING_DATASOURCE_URL/USERNAME/PASSWORD` environment variables instead.
- Every `git push` to `main` triggers an automatic redeploy.

## 11. Troubleshooting

| Problem | Fix |
|---|---|
| `Port 8080 was already in use` | Close the other app or set `server.port=8081` in `application.properties` |
| MySQL connection refused | MySQL service not running, or wrong username/password in `application-mysql.properties`; until fixed, use the H2 profile |
| Camera does not open | Must be localhost/HTTPS; check the browser padlock/permission; close other apps using the camera |
| Live detection says model unavailable | The TF.js model downloads from a CDN — you were offline. Capture/manual modes still work |
| Pages load but no data | Check `GET /api/health`; look at the running Spring Boot console for stack traces |
| OneDrive sync slows the project | Consider moving the folder out of OneDrive, or exclude `target/` from sync |
