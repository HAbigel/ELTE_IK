# PHP ZH – kereshető segédlet (ELTELE Cinema)

PHP 8+ • HTML + PHP • szerveroldali validáció • tömbök • SQLite • `Db` / PDO

A kódblokkok a kapott skeletonokba illeszthető minták. **Ne egyszerre másold be az összes alternatívát!** A mezőneveket, tömbkulcsokat, fájlneveket és SQL-oszlopokat mindig az aktuális feladathoz igazítsd. A megadott HTML `id`/`class` neveket és a tesztűrlapokat hagyd meg.

## Gyors kereső (Ctrl+F)

| Mit keresel? | Keresőszó / szakasz |
|---|---|
| Üres, hiányzó mező; POST; form-submitted | `T1a` |
| String hossza, név, email, egész szám, megengedett értékek | `T1b-e` |
| Állapottartó űrlap, hiba, success, value, selected | `T1f` |
| Dátum kiírása; foreach film; kép | `T2a-c` |
| Beágyazott tömb, vetítések, óraszűrés, üres lista | `T2d-f` |
| SELECT, filmek listázása; link id | `T3a` |
| Checkbox lista, value, commercials[] | `T3b` |
| INSERT, JSON, több kijelölt checkbox | `T3c-d` |
| GET id, részletező oldal, egyetlen rekord | `T3e` |
| JSON decode, checked, UPDATE | `T3f-h` |
| Nyers PDO, Db metódusok | `P3-DB` |
| GET keresés, szűrés, rendezés; tömbműveletek | `P2` |
| Radio, select, checkbox, textarea, dátum, regex, tartomány, jelszóegyezés | `P1` |
| CRUD, DELETE, UPDATE, COUNT, JOIN, több feltétel | `P3` |
| JSON fájl, fájlba mentés, session, cookie | `P4` |
| Átirányítás, több form, biztonság, gyakori hibák | `P5` |

## Alapszintaxis – gyors emlékeztető

```php
$name = $_POST['name'] ?? ''; // ?? = alapérték, ha nincs kulcs vagy null
$movie = ['id' => 1, 'title' => 'Film']; // asszociatív tömb
$movies[] = $movie;           // hozzáadás tömbhöz
$count = count($movies);     // elemszám
if ($count > 0) { /* ... */ }
foreach ($movies as $movie) { /* ... */ }
foreach ($movie as $key => $value) { /* ... */ }
```

```php
<?php if ($condition): ?>
  <p><?= htmlspecialchars($message, ENT_QUOTES, 'UTF-8') ?></p>
<?php else: ?>
  <p>Nincs adat</p>
<?php endif; ?>

<?php foreach ($items as $item): ?>
  <li><?= htmlspecialchars($item['title'], ENT_QUOTES, 'UTF-8') ?></li>
<?php endforeach; ?>
```

**Újrahasználható HTML-escape függvény** – minden olyan PHP oldal elejére, amelyik használja (oldalanként csak egyszer definiáld):

```php
function e($value): string {
    return htmlspecialchars((string)$value, ENT_QUOTES, 'UTF-8');
}
```

`<?= e($value) ?>` a HTML szövegben és idézőjeles attribútumban (pl. `value`, `src`). Számoknál `(int)` is használható. Az escape nem SQL-védelem és nem validáció; SQL-hez paraméterezett lekérdezés kell.

---

# I. A MINTAZH ÖSSZES FELADATA (40 pont)

## 1. Jegyvásárló űrlap – szerveroldali validáció (8 pont)

### T1a – POST felismerése, kötelező mezők (2p)

**Az `index.php` legeleji PHP blokkjába:** a skeleton `form-submitted` rejtett mezője azonosítja a beküldést. Minden mező alapértéke üres, hogy első megnyitáskor ne legyen hiba vagy sikerüzenet.

Az alábbi egyetlen PHP blokk megoldja az **a–e részfeladatot**. A `postText()` az esetleg tömbként beküldött mezőt is elutasítható üres értékként kezeli.

```php
<?php
function e($value): string {
    return htmlspecialchars((string)$value, ENT_QUOTES, 'UTF-8');
}
function postText(string $key): string {
    $v = $_POST[$key] ?? '';
    return is_string($v) ? $v : '';
}

$submitted = $_SERVER['REQUEST_METHOD'] === 'POST'
    && isset($_POST['form-submitted']);
$errors = [];
$name = $email = $tickets = $payment = '';

if ($submitted) {
    // Az értékeket eltesszük, így a form állapottartó lehet.
    $name = postText('name');
    $email = postText('email');
    $tickets = postText('tickets');
    $payment = postText('payment');

    // a. Kötelező mezők: hiányzik vagy üres / csak szóköz.
    $fields = compact('name', 'email', 'tickets', 'payment');
    foreach ($fields as $key => $value) {
        if (trim($value) === '') {
            $errors[$key] = 'A mező kitöltése kötelező!';
        }
    }

    // b. Név: legalább 3 karakter (UTF-8 karakterekkel is).
    if (!isset($errors['name']) && preg_match_all('/./us', trim($name)) < 3) {
        $errors['name'] = 'A név legalább 3 karakter legyen!';
    }

    // c. E-mail formátum.
    if (!isset($errors['email']) && filter_var(trim($email), FILTER_VALIDATE_EMAIL) === false) {
        $errors['email'] = 'Érvénytelen e-mail cím!';
    }

    // d. Egész szám 1 és 10 között (nem 2.5, nem abc, nem -3).
    $number = filter_var(trim($tickets), FILTER_VALIDATE_INT, [
        'options' => ['min_range' => 1, 'max_range' => 10]
    ]);
    if (!isset($errors['tickets']) && $number === false) {
        $errors['tickets'] = '1 és 10 közötti egész szám szükséges!';
    }

    // e. Fizetési mód: szigorú ellenőrzés az engedélyezett listában.
    if (!isset($errors['payment']) && !in_array($payment, ['cash', 'card'], true)) {
        $errors['payment'] = 'Csak cash vagy card választható!';
    }
}
$success = $submitted && count($errors) === 0;
?>
```

### T1b-e – validációs rövid receptek (4p)

| Elvárás | PHP ellenőrzés (hibás, ha…) |
|---|---|
| Kötelező | `trim($value) === ''` |
| Legalább 3 karakter | `mb_strlen(trim($value), 'UTF-8') < 3` (ha van mbstring) |
| ASCII string hossza | `strlen($value) < 3` (bájtot számol) |
| Email | `filter_var($email, FILTER_VALIDATE_EMAIL) === false` |
| Egész | `filter_var($value, FILTER_VALIDATE_INT) === false` |
| Egész tartomány | `filter_var($value, FILTER_VALIDATE_INT, ['options'=>['min_range'=>1,'max_range'=>10]]) === false` |
| Engedélyezett érték | `!in_array($value, ['cash','card'], true)` |

- `isset($_POST['x'])`: van nem-null érték, attól még lehet `''`.
- `empty($_POST['x'])`: a `'0'` stringet is üresnek tekinti! Kötelező számmezőnél inkább `trim(...) === ''`.
- `is_numeric('2.5')` igaz, tehát **nem elég egész számhoz**.
- `intval('2.5')` → 2: konvertálás, **nem validálás**. Előbb validálj.
- `filter_var(..., FILTER_VALIDATE_INT)` eredménye szám vagy `false`; használj `=== false`-t, mert a 0 érvényes egész lehet.
- HTML `required`, `min`, `max`, `type` megkerülhető; `novalidate` csak a böngészős validációt kapcsolja ki.

### T1f – állapottartó form, hibaüzenetek, success (2p)

**HTML-ben** az eredeti inputokat és select opciókat módosítsd; az eredeti címkéket, formot és gombokat hagyd meg. A megfelelő mezők alá írhatod a hibákat:

```php
<input id="name" name="name" type="text" value="<?= e($name) ?>" />
<?php if (isset($errors['name'])): ?>
  <div class="error"><?= e($errors['name']) ?></div>
<?php endif; ?>

<input id="email" name="email" type="text" value="<?= e($email) ?>" />
<?php if (isset($errors['email'])): ?>
  <div class="error"><?= e($errors['email']) ?></div>
<?php endif; ?>

<input id="tickets" name="tickets" type="number" min="1" max="10"
       value="<?= e($tickets) ?>" />
<?php if (isset($errors['tickets'])): ?>
  <div class="error"><?= e($errors['tickets']) ?></div>
<?php endif; ?>

<select id="payment" name="payment">
  <option value="" <?= $payment === '' ? 'selected' : '' ?>>- Válassz / Choose -</option>
  <option value="cash" <?= $payment === 'cash' ? 'selected' : '' ?>>Cash</option>
  <option value="card" <?= $payment === 'card' ? 'selected' : '' ?>>Card</option>
</select>
<?php if (isset($errors['payment'])): ?>
  <div class="error"><?= e($errors['payment']) ?></div>
<?php endif; ?>
```

**A form után** a skeleton feltétel nélküli `#success` elemét cseréld erre:

```php
<?php if ($success): ?>
  <div id="success">Sikeres jegyvásárlás! / Booking successful!</div>
<?php endif; ?>
```

**Alternatíva:** ha egy helyen kéred az összes hibát, a mezők alatti div-ek helyett (nem mellett) a skeleton `ul.error` elemét cseréld erre:

```php
<?php if (!empty($errors)): ?>
  <ul class="error">
    <?php foreach ($errors as $field => $error): ?>
      <li><?= e($field) ?>: <?= e($error) ?></li>
    <?php endforeach; ?>
  </ul>
<?php endif; ?>
```

Állapottartás szabálya: `input value`, `select option selected`, `checkbox/radio checked`, `textarea` belső tartalom. A `selected="false"` és a `checked="false"` HTML-ben is kijelölést jelent! Hamis esetben az attribútumot teljesen hagyd el.

Megjegyzés: a böngésző a `type="number"` mezőben az `abc` értéket nem tudja megjeleníteni, még ha a PHP meg is őrzi. Ha a követelmény szó szerint minden hibás érték megjelenítése, csak engedélyezett skeleton-módosítás esetén használd a `type="text" inputmode="numeric"` változatot. A `bitcoin` sem választható ki a két engedélyezett option közül; ilyenkor marad a választás nélküli állapot és a hibaüzenet.

**Gyors teszt:** első GET → nincs hiba, nincs success; érvényes POST → success; hiányzó / rövid / rossz email / `abc`, `-3`, `2.5`, `11` / `bitcoin` → a megfelelő hiba, nincs success. Érvényes többi érték megmarad.

---

## 2. Filmek és vetítések – dinamikus listázás és szűrés (12 pont)

Adatforrás: `data.php`, benne `$current_datetime`, `get_datetime_hour()`, `$movies` (filmenként `id`, `title`, `poster`, `screenings`). `require_once` betölti a változókat és függvényeket.

### T2a-c – dátum, foreach, dinamikus cím, poszter (1+2+2p)

**Az oldal tetején** (a skeleton meglévő `require_once` sorát csak egyszer tartsd meg):

```php
<?php
require_once 'data.php';
function e($value): string {
    return htmlspecialchars((string)$value, ENT_QUOTES, 'UTF-8');
}
$current_hour = get_datetime_hour($current_datetime);
?>
```

**a.** A `#now` elemben a beégetett példadátum helyére:

```php
<h1 id="now">2. feladat / Task 2 - Vetítések / Screenings <?= e($current_datetime) ?></h1>
```

**b–c.** A HTML megismétlésének általános mintája:

```php
<?php foreach ($movies as $movie): ?>
  <h2><?= e($movie['title']) ?></h2>
  <img src="<?= e($movie['poster']) ?>" alt="Film poszter / Movie poster" class="poster" />
<?php endforeach; ?>
```

Ez csak a szintaxis: a tényleges megoldásban az egész `.movie` elemet ismételd (lásd alább).

### T2d-f – belső foreach, óraszűrés, üres találat (2+3+2p)

**A `#movie-list` teljes mintatartalmát cseréld le** a következőre. Ez egyben a b–f részfeladat kész megoldása:

```php
<section id="movie-list">
  <?php foreach ($movies as $movie): ?>
    <article class="movie">
      <div class="movie-content">
        <img src="<?= e($movie['poster']) ?>" alt="Film poszter / Movie poster" class="poster" />
        <div class="info">
          <h2><?= e($movie['title']) ?></h2>
          <ul class="screening-list">
            <?php $hasScreening = false; ?>
            <?php foreach ($movie['screenings'] as $time): ?>
              <?php if (get_datetime_hour($time) < $current_hour) continue; ?>
              <?php $hasScreening = true; ?>
              <li><?= e($time) ?></li>
            <?php endforeach; ?>
            <?php if (!$hasScreening): ?>
              <li>A mai napon nem esedékes több vetítés. / No more screenings of this movie today.</li>
            <?php endif; ?>
          </ul>
        </div>
      </div>
    </article>
  <?php endforeach; ?>
</section>
```

Lényeg: `continue` kihagyja az aktuális belső ciklus elemet. A `$hasScreening` változó **filmenként** újra `false`, csak egy kiírt vetítés állítja át.

**Alternatíva – `array_filter()`**: ha előre akarod eltárolni a szűrt listát, a belső lista helyett:

```php
<?php
$remaining = array_filter($movie['screenings'], function ($time) use ($current_hour) {
    return get_datetime_hour($time) >= $current_hour;
});
?>
<ul class="screening-list">
  <?php if (count($remaining) === 0): ?>
    <li>A mai napon nem esedékes több vetítés. / No more screenings of this movie today.</li>
  <?php else: ?>
    <?php foreach ($remaining as $time): ?>
      <li><?= e($time) ?></li>
    <?php endforeach; ?>
  <?php endif; ?>
</ul>
```

Óra kinyerése egy `HH:MM` stringből másik lehetséges megoldással: `(int) explode(':', $time)[0]` vagy `(int) substr($time, 0, 2)`. A feladat azonban kéri a megadott `get_datetime_hour($current_datetime)` használatát. A függvény a tiszta `HH:MM` formátumon is működik.

**Fontos:** csak az órát hasonlítsd, ne a pontos percet! `14:59`-es aktuális idő esetén is megmarad a `14:10`. A `00:50` órája 0, ezért 14 órakor kiszűrendő; a feladat nem kéri a másnapi átgördülés kezelését. Szűrés után minden film maradjon a listában, még üres vetítési listával is.

Tesztötlet: `$current_datetime = '06.04. Csütörtök 23:00'` → néhány filmnek már nincs vetítése, ezért pontosan egy fallback li kell.

---

## 3. Film admin – SQLite CRUD, checkbox, JSON (20 pont)

Sémák (a `setup.php` alapján):

- `movies(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, duration INTEGER NOT NULL, commercials TEXT NOT NULL)`
- `commercials(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL)`
- A `movies.commercials` mező JSON-szöveg, pl. `[1,2]`. Üres lista: `[]`. Ne keverd a JSON-t a vesszővel elválasztott formátummal! A setup JSON-t használ, ezért maradj ennél.

Kapcsolat már megvan mindkét oldalon:

```php
require_once 'db.class.php';
use Webprogramming\Db;
$db = new Db('sqlite:./cinema.db');
```

`$db->query($sql, $params)` → SELECT eredménye: sorok tömbje; `$db->execute($sql, $params)` → INSERT / UPDATE / DELETE sikeressége. SQL paraméterekhez `:title` és `['title' => $title]`.

### T3a – index.php – filmek listázása (2p)

**PHP részben** a kapcsolat után (a teljes c–d megoldás végén legyenek ezek a SELECT-ek):

```php
$movies = $db->query('SELECT * FROM movies ORDER BY id');
$commercials = $db->query('SELECT * FROM commercials ORDER BY id');
```

**HTML `#movie-list` alatti eredeti ul helyére** (az `e()` segédfüggvényt definiáld):

```php
<ul>
  <?php foreach ($movies as $movie): ?>
    <li><a href="movie.php?id=<?= (int)$movie['id'] ?>">
      <?= e($movie['title']) ?> (<?= (int)$movie['duration'] ?> perc / minutes)
    </a></li>
  <?php endforeach; ?>
</ul>
```

### T3b – index.php – checkboxok az adatbázisból (2p)

A minta checkbox helyére (a fieldset és legend marad):

```php
<?php foreach ($commercials as $commercial): ?>
  <label>
    <input type="checkbox" name="commercials[]" value="<?= (int)$commercial['id'] ?>" />
    <?= (int)$commercial['id'] ?> - <?= e($commercial['title']) ?>
  </label>
<?php endforeach; ?>
```

`name="commercials[]"` miatt PHP-ban `$_POST['commercials']` tömb (pl. `['1','3']`). Ha egy sincs bejelölve, a kulcs hiányzik, ezért `$_POST['commercials'] ?? []`. A `value` legyen az id, ne a cím!

### T3c-d – index.php – INSERT cím, hossz és reklámok JSON-ként (2+3p)

**Teljes PHP blokk a kapcsolat után (a–d együtt):** POST feldolgozás **minden HTML előtt**. Az alábbi megoldás az érvénytelen vagy ismeretlen reklámazonosítókat is kiszűri. A szerveroldali title/duration ellenőrzés nem külön mintafeladat, de hasznos.

```php
function e($value): string {
    return htmlspecialchars((string)$value, ENT_QUOTES, 'UTF-8');
}

// A beküldött checkbox értékekből engedélyezett egész id-k listája.
function selectedIds($raw, array $commercials): array {
    $allowed = array_map('intval', array_column($commercials, 'id'));
    $ids = [];
    foreach (is_array($raw) ? $raw : [] as $value) {
        if (!is_string($value) && !is_int($value)) continue;
        $id = filter_var($value, FILTER_VALIDATE_INT);
        if ($id !== false && in_array($id, $allowed, true)) {
            $ids[] = $id;
        }
    }
    return array_values(array_unique($ids));
}

$commercials = $db->query('SELECT * FROM commercials ORDER BY id');
$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'add-movie') {
    $title = is_string($_POST['title'] ?? null) ? trim($_POST['title']) : '';
    $duration = filter_var($_POST['duration'] ?? '', FILTER_VALIDATE_INT, [
        'options' => ['min_range' => 1]
    ]);
    $ids = selectedIds($_POST['commercials'] ?? [], $commercials);

    if ($title === '' || $duration === false) {
        $error = 'Cím és pozitív egész hossz szükséges!';
    } else {
        $db->execute(
            'INSERT INTO movies (title, duration, commercials) VALUES (:title, :duration, :commercials)',
            ['title' => $title, 'duration' => $duration, 'commercials' => json_encode($ids)]
        );
        header('Location: index.php');
        exit;
    }
}
$movies = $db->query('SELECT * FROM movies ORDER BY id');
```

Opcionális hibaüzenet a form elé (ha a fenti `$error` változót használod):

```php
<?php if ($error !== ''): ?>
  <p class="error"><?= e($error) ?></p>
<?php endif; ?>
```

**Rövid recept**, ha a feladat szokásos, szabályos POST adatokkal számol:

```php
$ids = array_map('intval', $_POST['commercials'] ?? []);
$json = json_encode($ids); // [1,3] vagy []
```

Ez a rövid változat nem ellenőrzi a manipulált POST adatot; a teljes példában szereplő `selectedIds()` használata biztonságosabb. `array_values()` fontos, mert nem folytonos numerikus kulcsok esetén a `json_encode` objektumot is készíthet tömb helyett.

### T3e – movie.php – egy film betöltése GET id alapján (2p)

A linket az indexen a T3a már megoldotta: `movie.php?id=...`.

**A `movie.php` kapcsolat utáni PHP részében** a lekérés kezdete:

```php
$id = filter_var($_GET['id'] ?? '', FILTER_VALIDATE_INT, [
    'options' => ['min_range' => 1]
]);
if ($id === false) {
    http_response_code(400);
    exit('Hiányzó vagy hibás id.');
}

$rows = $db->query('SELECT * FROM movies WHERE id = :id', ['id' => $id]);
$movie = $rows[0] ?? null; // query() fetchAll()-t ad, ezért kell [0]!
if ($movie === null) {
    http_response_code(404);
    exit('A film nem található.');
}
```

**HTML – `#movie-detail`:**

```php
<section id="movie-detail">
  <h2><?= e($movie['title']) ?></h2>
  <p>Hossz / Duration: <?= (int)$movie['duration'] ?> perc / minutes</p>
</section>
```

### T3f-h – movie.php – checkboxok, checked, UPDATE (2+3+4p)

**A T3e PHP blokkja után (még HTML előtt):** az `e()` és `selectedIds()` függvényt másold át T3c-d-ből ebbe az önálló PHP fájlba, vagy tedd közös `helpers.php`-ba és töltsd be mindkét fájlban `require_once`-szal.

```php
$commercials = $db->query('SELECT * FROM commercials ORDER BY id');

// h. Módosítás mentése: a régi reklámlista teljes felülírása.
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $ids = selectedIds($_POST['commercials'] ?? [], $commercials);
    $db->execute(
        'UPDATE movies SET commercials = :commercials WHERE id = :id',
        ['commercials' => json_encode($ids), 'id' => $id]
    );
    header('Location: movie.php?id=' . $id);
    exit;
}

// g. A tárolt JSON visszaalakítása array-é, egységes int típusokra.
$savedIds = json_decode($movie['commercials'], true);
$savedIds = is_array($savedIds) ? array_map('intval', $savedIds) : [];
```

**HTML – az eredeti checkboxot cseréld** a `#commercial-editor` formjában erre (a Save gomb marad). A form maradhat `method="post"`, mert az aktuális URL-ben megmarad az id. Explicit action is használható:

```php
<form method="post" action="movie.php?id=<?= $id ?>">
  <?php foreach ($commercials as $commercial): ?>
    <label>
      <input type="checkbox" name="commercials[]"
             value="<?= (int)$commercial['id'] ?>"
             <?= in_array((int)$commercial['id'], $savedIds, true) ? 'checked' : '' ?> />
      <?= (int)$commercial['id'] ?> - <?= e($commercial['title']) ?>
    </label>
  <?php endforeach; ?>
  <button type="submit">Ment / Save</button>
</form>
```

`json_decode($json, true)` asszociatív tömb értelmezést kér. A JSON számok int-ként érkeznek, a HTML POST stringként, a PDO eredmény típusa is változhat → egységes `(int)` + `in_array(..., true)`.

**Teszt:** új film 2 reklámmal → lista és adatbázis tartalmazza; új film reklám nélkül → `[]`; részletező oldal → az elmentettek checked; az összes checkbox törlése → `[]`; másik film nem módosul; frissítés és másik böngésző → változás megmarad. `setup.php` csak resetelésre való, ne módosítsd vagy hívd meg mentéskor.

---
# II. HASONLÓ SZINTŰ, VÁRHATÓ ZH-FELADATTÍPUSOK

Az alábbiak önálló, átírható receptek, nem mind részei a mintazh-nak. Az `e()` függvény az elején található; a változóneveket igazítsd az adott skeletonhoz.

## P1 – Egyéb űrlapok és validáció

### P1.1 – GET vs POST, mezőnevek, több külön űrlap

```php
// GET: pl. index.php?q=film&min=10
$q = $_GET['q'] ?? '';
// POST: pl. <form method="post"><input name="title"> ...
$title = $_POST['title'] ?? '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') { /* feldolgozás */ }
```

A szerver a `name` attribútum alapján kap adatot, nem az `id` alapján. A `disabled` mezőket és a nem kijelölt checkboxokat nem küldi a böngésző; a `readonly` mezőket igen.

Több form esetén (például login, add, edit, delete) külön műveletet jelölő hidden input:

```html
<form method="post">
  <input type="hidden" name="action" value="delete" />
  <input type="hidden" name="id" value="5" />
  <button type="submit">Törlés</button>
</form>
```

```php
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    switch ($_POST['action'] ?? '') {
        case 'add':    /* INSERT */ break;
        case 'delete': /* DELETE */ break;
        case 'edit':   /* UPDATE */ break;
    }
}
```

### P1.2 – Validációs sablonok (regex, dátum, URL, szám, tartomány)

Az alábbi kifejezésekben `$v` a beolvasott string, `$n` az adott szűrővel már validált szám. A feltételek hibát jelentenek. Először ellenőrizd a típusokat és kötelező mezőket, ahogy a T1a csinálja.

| Követelmény | Hibafeltétel / recept |
|---|---|
| Nem üres | `trim($v) === ''` |
| Max. 30 karakter | `mb_strlen($v, 'UTF-8') > 30` (mbstring) |
| Pontosan 6 ASCII számjegy (irányítószám/kód) | `!preg_match('/^[0-9]{6}$/D', $v)` |
| Csak angol betű, szám, aláhúzás | `!preg_match('/^[a-zA-Z0-9_]+$/D', $v)` |
| Kis- vagy nagybetűtől független keresés | `stripos($text, $q) === false` (nincs találat) |
| Valós szám, pl. ár | `filter_var($v, FILTER_VALIDATE_FLOAT) === false` |
| Szigorúan pozitív szám | `$n <= 0` |
| 0–100 tartomány | `$n < 0 || $n > 100` |
| URL | `filter_var($v, FILTER_VALIDATE_URL) === false` (ha csak web URL kell, külön http/https ellenőrzés) |
| Két mező egyezése | `$password !== $confirmation` |
| Engedélyezett típusok | `!in_array($v, ['a','b','c'], true)` |
| Egyedi cím / név | `count($db->query('SELECT id FROM movies WHERE title = :title', ['title' => $v])) > 0` |
| Legalább 1 checkbox | `count($ids) === 0` |
| Max. 3 checkbox | `count($ids) > 3` |

Példa: HTML `type="date"` (YYYY-MM-DD) dátum szigorú ellenőrzése:

```php
$date = $_POST['date'] ?? '';
$d = is_string($date) && preg_match('/^\d{4}-\d{2}-\d{2}$/D', $date)
    ? DateTimeImmutable::createFromFormat('!Y-m-d', $date)
    : false;
if ($d === false || $d->format('Y-m-d') !== $date) {
    $errors['date'] = 'Hibás dátum!';
} elseif ($d < new DateTimeImmutable('today')) {
    $errors['date'] = 'Nem lehet múltbeli dátum!';
}
```

Példa: két szám között összefüggés (csak helyesen validált számokon):

```php
if ($min > $max) {
    $errors['max'] = 'A maximum legalább a minimum legyen!';
}
```

### P1.3 – Állapottartó radio, checkbox, select, textarea

```php
<?php
$type = $_POST['type'] ?? '';
$agree = isset($_POST['agree']) && $_POST['agree'] === 'yes';
$comment = is_string($_POST['comment'] ?? null) ? $_POST['comment'] : '';
$selected = is_array($_POST['tags'] ?? null) ? $_POST['tags'] : [];
?>
<label><input type="radio" name="type" value="a" <?= $type === 'a' ? 'checked' : '' ?>> A</label>
<label><input type="radio" name="type" value="b" <?= $type === 'b' ? 'checked' : '' ?>> B</label>
<label><input type="checkbox" name="agree" value="yes" <?= $agree ? 'checked' : '' ?>> Elfogadom</label>
<textarea name="comment"><?= e($comment) ?></textarea>
```

Dinamikus select, egy választás:

```php
<select name="type">
  <option value="">Válassz!</option>
  <?php foreach (['a' => 'A típus', 'b' => 'B típus'] as $value => $label): ?>
    <option value="<?= e($value) ?>" <?= $type === $value ? 'selected' : '' ?>><?= e($label) ?></option>
  <?php endforeach; ?>
</select>
```

Többértékű select (`multiple`) és/vagy checkbox lista: `name="tags[]"`, egy `value` elemenként. A mezőértékek stringek. Érvényes tags és minimális szám ellenőrzése:

```php
$allowed = ['php', 'js', 'html'];
$tags = $_POST['tags'] ?? [];
if (!is_array($tags)) {
    $errors['tags'] = 'Hibás lista!';
} else {
    foreach ($tags as $tag) {
        if (!in_array($tag, $allowed, true)) $errors['tags'] = 'Ismeretlen elem!';
    }
    if (count($tags) < 1) $errors['tags'] = 'Legalább egy szükséges!';
}
```

```php
<?php foreach ($allowed as $tag): ?>
  <label><input type="checkbox" name="tags[]" value="<?= e($tag) ?>"
      <?= in_array($tag, $selected, true) ? 'checked' : '' ?>><?= e($tag) ?></label>
<?php endforeach; ?>
```

### P1.4 – Hibák száma, field-level validáció, sikeres POST feldolgozása

```php
$errors = [];
if ($submitted) {
    // ... ellenőrzések, $errors['mező'] = 'hiba';
    if (empty($errors)) {
        // Csak itt ments adatbázisba, fájlba, sessionbe stb.
    }
}
$success = $submitted && empty($errors);
```

Első oldalbetöltéskor ne fussanak a kötelezőmező-ellenőrzések. Hibás beküldésnél ne ments, és ne irányíts át, különben elveszhet az állapottartás/hibaüzenet.

---

## P2 – PHP tömbök, GET szűrés, keresés, rendezés, összesítés

A példákban `$movies` sorai asszociatív tömbök (`id`, `title`, `duration`), vagy a data.php szerint `screenings` tömböt tartalmaznak.

### P2.1 – Egyszerű, beágyazott, asszociatív tömb; keresés id alapján

```php
$items = [ ['id'=>1, 'title'=>'A'], ['id'=>2, 'title'=>'B'] ];
$indexed = array_column($items, null, 'id'); // [1 => teljes sor, 2 => teljes sor]
$ids = array_column($items, 'id');           // [1, 2]
$titles = array_column($items, 'title');     // ['A', 'B']
$item = $indexed[2] ?? null;                 // vagy null, ha nincs
```

Ha nincs indexelve a tömb, `foreach` és `break`:

```php
$found = null;
foreach ($items as $item) {
    if ((int)$item['id'] === $id) { // $id legyen előzőleg validált egész
        $found = $item;
        break;
    }
}
```

Ha valóban az indexet kell keresni, `array_search($needle, $array, true)` → kulcs vagy `false`; `!== false`, mert a 0 is lehet találat.

### P2.2 – Szűrés, GET keresés (array_filter, több feltétel)

Példa keresőűrlap:

```php
<?php $q = is_string($_GET['q'] ?? null) ? trim($_GET['q']) : ''; ?>
<form method="get">
  <input name="q" value="<?= e($q) ?>" placeholder="Keresés" />
  <button type="submit">Keres</button>
</form>
```

```php
$filtered = array_filter($movies, fn($m) =>
    $q === '' || stripos($m['title'], $q) !== false
);
// Több feltétel: && (ÉS), || (VAGY).
$longMovies = array_filter($movies, fn($m) =>
    (int)$m['duration'] >= 90 && (int)$m['duration'] <= 120
);
$filtered = array_values($filtered); // ha 0-tól folytonos indexek kellenek
```

Unicode case-insensitive kereséshez, ha van mbstring: `mb_stripos($m['title'], $q, 0, 'UTF-8') !== false`. `stripos` találatkor pozíciót ad, a 0 is jó találat.

Alternatíva `foreach`-csel:

```php
$filtered = [];
foreach ($movies as $movie) {
    if ((int)$movie['duration'] >= 90) $filtered[] = $movie;
}
```

A `$filtered` tömböt listázd. Ha üres, `if (empty($filtered))` → „Nincs találat”.

### P2.3 – Rendezés (sort, usort, asort, ksort)

```php
sort($numbers);       // növekvő érték, újraindexel
rsort($numbers);      // csökkenő érték, újraindexel
asort($scores);       // érték szerint nő, kulcsok megmaradnak
ksort($scores);       // kulcs szerint nő

// Asszociatív sorok rendezése oszlop szerint:
usort($movies, fn($a, $b) => (int)$a['duration'] <=> (int)$b['duration']);
usort($movies, fn($a, $b) => (int)$b['duration'] <=> (int)$a['duration']); // csökkenő
usort($movies, fn($a, $b) => strcasecmp($a['title'], $b['title']));
// Több kulcs: előbb hossz, egyenlőség esetén cím.
usort($movies, fn($a, $b) => ((int)$a['duration'] <=> (int)$b['duration'])
    ?: strcasecmp($a['title'], $b['title']));
```

`usort` helyben módosítja a tömböt, nem a rendezett tömböt adja vissza. A `<=>` operátor -1 / 0 / 1 értéket ad összehasonlításhoz. A `strcasecmp` egyszerű kis-/nagybetűfüggetlen sorrend, nem magyar nyelvi kolláció.

### P2.4 – Darabszám, összeg, átlag, minimum, maximum, csoportosítás

```php
$durations = array_map('intval', array_column($movies, 'duration'));
$count = count($durations);
$sum = array_sum($durations);
$avg = $count > 0 ? $sum / $count : 0;
$min = $count > 0 ? min($durations) : null;
$max = $count > 0 ? max($durations) : null;
```

Feltételes darabszám: `count(array_filter($movies, fn($m) => $m['duration'] > 120))`.

Legnagyobb rekord (nem csak érték):

```php
$longest = null;
foreach ($movies as $movie) {
    if ($longest === null || (int)$movie['duration'] > (int)$longest['duration']) {
        $longest = $movie;
    }
}
```

Összes vetítés száma (nested array):

```php
$total = 0;
foreach ($movies as $movie) $total += count($movie['screenings']);
```

Csoportosítás (ha `$items` sorainak van `category` mezője):

```php
$groups = [];
foreach ($items as $item) {
    $groups[$item['category']][] = $item;
}
foreach ($groups as $category => $group) {
    // $category a kulcs, count($group) az adott csoport mérete
}
```

`array_count_values(array_column($items, 'category'))` egyes string/int értékek előfordulását számolja.

### P2.5 – array_map, implode, explode, egyedi értékek

```php
$ids = array_map('intval', ['1','2','3']);      // [1,2,3]
$unique = array_values(array_unique($ids));     // duplikátumok törlése
$text = implode(', ', $titles);                // tömb -> string
$parts = explode(',', '1,2,3');                // string -> ['1','2','3']
$parts = array_map('trim', $parts);             // whitespace törlés minden elemből
$json = json_encode($unique);                  // tömb -> JSON
$array = json_decode($json, true);             // JSON -> PHP
```

### P2.6 – Időpontok és dátumok; óra vs teljes idő

```php
$hour = (int) explode(':', '14:45')[0];
// HH:MM -> perc éjféltől: pontos összehasonlításhoz.
function minutes(string $time): int {
    [$h, $m] = array_map('intval', explode(':', $time));
    return $h * 60 + $m;
}
$isLater = minutes('14:45') >= minutes('14:30');
```

Ez a pontos perces összehasonlítás **nem** a T2 e) megoldása (ott csak órát nézünk). Egységes `HH:MM` formátumnál string összehasonlítás is működik aznap: `$time >= '14:30'`.

```php
$today = date('Y-m-d');
$now = date('H:i');
$dt = new DateTimeImmutable('2026-06-04 14:00');
$formatted = $dt->format('m.d. H:i');
$next = $dt->modify('+30 minutes');
```

Ha a feladat megadott időváltozót használ, ne cseréld a tényleges `date()` / `now` értékre. Magyar napnévhez külön tömb / leképezés használható (a `format('l')` angol napnevet ad).

---

## P3 – Adatbázis / SQLite – további CRUD és SQL-receptek

### P3-DB – Db osztály és nyers PDO

| Művelet | Pontosan a megadott Db osztályhoz |
|---|---|
| Kapcsolat | `$db = new Db('sqlite:./cinema.db');` |
| Több rekord | `$rows = $db->query('SELECT * FROM movies');` |
| Egy rekord | `$row = $db->query('SELECT * FROM movies WHERE id=:id', ['id'=>$id])[0] ?? null;` |
| INSERT/UPDATE/DELETE | `$db->execute($sql, $params);` |
| Új id | `$id = $db->getLastInsertedId();` (INSERT után) |
| A PDO objektum | `$pdo = $db->getConnection();` |

A kapott `Db::query()` `fetchAll()`-t hív. Ezért nem közvetlenül egy rekord, hanem 0 vagy több sor tömbje. Nincs `fetch()` vagy `fetchAll()` hívás közvetlenül a `$db->query(...)` eredményén!

Nyers **PDO alternatíva**, ha nincs Db osztály a valós ZH-n (ne keverd a két interfészt):

```php
$pdo = new PDO('sqlite:' . __DIR__ . '/cinema.db');
$pdo->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
$pdo->setAttribute(PDO::ATTR_DEFAULT_FETCH_MODE, PDO::FETCH_ASSOC);

// Több sor, paraméteres SELECT
$stmt = $pdo->prepare('SELECT * FROM movies WHERE duration >= :min');
$stmt->execute(['min' => 100]);
$movies = $stmt->fetchAll();

// Egy sor
$stmt = $pdo->prepare('SELECT * FROM movies WHERE id = :id');
$stmt->execute(['id' => $id]);
$movie = $stmt->fetch(); // egy sor vagy false!
if ($movie === false) { http_response_code(404); exit('Nincs ilyen film.'); }

// Írás
$stmt = $pdo->prepare('UPDATE movies SET title = :title WHERE id = :id');
$stmt->execute(['title' => $title, 'id' => $id]);
```

Mindig paraméterként add át a külső adatokat, ne SQL string interpolációba. Például `WHERE id = :id`, majd `['id' => $id]`; `WHERE title = '$title'` veszélyes.

### P3.1 – SELECT, WHERE, ORDER BY, LIMIT, LIKE, keresés GET alapján

```php
$movies = $db->query('SELECT id, title, duration FROM movies ORDER BY title ASC');
$movies = $db->query('SELECT * FROM movies WHERE duration BETWEEN :min AND :max',
    ['min'=>90, 'max'=>120]);
$movies = $db->query('SELECT * FROM movies ORDER BY duration DESC LIMIT 5');
$movies = $db->query('SELECT * FROM movies WHERE title LIKE :q ORDER BY title',
    ['q' => '%' . $q . '%']); // $q: előzőleg kiolvasott GET string
```

`%` tetszőleges számú karakter; `_` egy karakter a LIKE mintában. Ha szó szerinti `%` / `_` keresés kell, külön escape-eleni szükséges. A SQLite LIKE alapból az ASCII betűk kis-/nagybetű különbségét nem veszi figyelembe, nem teljes Unicode keresés.

GET paraméterből rendezés: az oszlopnevet nem lehet `:column` paraméterként behelyettesíteni. Használj engedélyezett listát!

```php
$sort = $_GET['sort'] ?? 'title';
$sort = in_array($sort, ['title','duration','id'], true) ? $sort : 'title';
$dir = ($_GET['dir'] ?? '') === 'desc' ? 'DESC' : 'ASC';
$movies = $db->query("SELECT * FROM movies ORDER BY $sort $dir");
```

### P3.2 – INSERT, UPDATE, DELETE (szerkesztés, törlés, új id)

```php
// Az értékeket előtte olvasd be és validáld; $id a kiválasztott rekord azonosítója.
$db->execute('INSERT INTO movies (title, duration, commercials) VALUES (:title, :duration, :c)',
    ['title'=>$title, 'duration'=>$duration, 'c'=>'[]']);
$newId = $db->getLastInsertedId();

$db->execute('UPDATE movies SET title = :title, duration = :duration WHERE id = :id',
    ['title'=>$title, 'duration'=>$duration, 'id'=>$id]);

$db->execute('DELETE FROM movies WHERE id = :id', ['id'=>$id]);
```

**UPDATE és DELETE esetében soha ne felejtsd le a WHERE id feltételt!** A feladat szerinti módosított oszlopokat add meg, ne írd felül az összes többit szükségtelenül.

Törlés POST formmal, ID hidden input (például egy film listaelemében):

```php
<form method="post">
  <input type="hidden" name="action" value="delete">
  <input type="hidden" name="id" value="<?= (int)$movie['id'] ?>">
  <button type="submit">Törlés</button>
</form>
```

A PHP elején:

```php
if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'delete') {
    $id = filter_var($_POST['id'] ?? '', FILTER_VALIDATE_INT, ['options'=>['min_range'=>1]]);
    if ($id === false) { http_response_code(400); exit('Hibás id.'); }
    $db->execute('DELETE FROM movies WHERE id = :id', ['id' => $id]);
    header('Location: index.php');
    exit;
}
```

Szerkesztő űrlapon az alapérték a DB rekord, de érvénytelen POST-nál a beküldött stringet tartsd meg:

```php
$title = is_string($_POST['title'] ?? null) ? $_POST['title'] : $movie['title'];
```

```php
<input name="title" value="<?= e($title) ?>">
```

### P3.3 – COUNT, SUM, AVG, MIN, MAX, DISTINCT, GROUP BY

```php
$count = (int)$db->query('SELECT COUNT(*) AS n FROM movies')[0]['n'];
$avg = $db->query('SELECT AVG(duration) AS avg_duration FROM movies')[0]['avg_duration'];
$max = $db->query('SELECT MAX(duration) AS max_duration FROM movies')[0]['max_duration'];
$longest = $db->query('SELECT * FROM movies ORDER BY duration DESC LIMIT 1')[0] ?? null;
$unique = $db->query('SELECT DISTINCT duration FROM movies');
```

Az AVG / MAX eredménye üres táblánál `null` lehet. `COUNT(*)` = 0.

Példa másik sémánál: ha van `category` oszlop:

```sql
SELECT category, COUNT(*) AS n
FROM items
GROUP BY category
HAVING COUNT(*) >= 2
ORDER BY n DESC;
```

`WHERE` a sorokat szűri csoportosítás előtt, `HAVING` a csoportokat szűri.

### P3.4 – JOIN (ha valódi idegen kulcs vagy kapcsolótábla van)

A konkrét mintazh **nem** ezzel tárolja a reklámkapcsolatot. Ha viszont pl. `screenings(movie_id, time)` tábla is van:

```sql
SELECT m.id, m.title, s.time
FROM movies AS m
JOIN screenings AS s ON s.movie_id = m.id
WHERE m.id = :id;
```

`INNER JOIN` csak az egyező sorokat, `LEFT JOIN` bal oldali sort találat nélkül is visszaadja. Példa filmenkénti vetítésszám minden filmre:

```sql
SELECT m.id, m.title, COUNT(s.movie_id) AS n
FROM movies AS m
LEFT JOIN screenings AS s ON s.movie_id = m.id
GROUP BY m.id, m.title;
```

Ha a ZH külön kapcsolótáblát ad (pl. `movie_commercial(movie_id, commercial_id)`):

```sql
SELECT c.id, c.title
FROM commercials AS c
JOIN movie_commercial AS mc ON mc.commercial_id = c.id
WHERE mc.movie_id = :id;
```

Kapcsolatok mentésekor a régi sorok törlése és újak beszúrása együtt (tranzakció). Csak ilyen sémánál, nem a mintazh JSON-os oszlopánál:

```php
$pdo = $db->getConnection();
$pdo->beginTransaction();
try {
    $db->execute('DELETE FROM movie_commercial WHERE movie_id=:id', ['id'=>$id]);
    foreach ($ids as $cid) {
        $db->execute('INSERT INTO movie_commercial (movie_id, commercial_id) VALUES (:m, :c)',
            ['m'=>$id, 'c'=>$cid]);
    }
    $pdo->commit();
} catch (Throwable $ex) {
    $pdo->rollBack();
    throw $ex;
}
```

### P3.5 – JSON-ban tárolt ID-lista alapján címek kiírása

A mintazh reklámok címeihez is alkalmazható, ha a feladat listázást kér, nem editort:

```php
$commercialById = array_column($commercials, 'title', 'id');
$decoded = json_decode($movie['commercials'], true);
$ids = is_array($decoded) ? $decoded : [];
$names = [];
foreach ($ids as $id) {
    if (isset($commercialById[$id])) $names[] = $commercialById[$id];
}
```

```php
<p><?= e(implode(', ', $names)) ?></p>
```

Szűrés adott reklám alapján (ha `$wantedId` validált int):

```php
$filtered = array_filter($movies, function ($movie) use ($wantedId) {
    $ids = json_decode($movie['commercials'], true);
    return is_array($ids) && in_array($wantedId, array_map('intval', $ids), true);
});
```

---

## P4 – Perzisztencia más feladattípusokban (JSON fájl, session, cookie)

### P4.1 – JSON fájl beolvasása és írása (adatbázis nélküli feladat)

```php
$file = __DIR__ . '/data.json';
$content = file_exists($file) ? file_get_contents($file) : '[]';
if ($content === false) exit('Nem olvasható az adatfájl.');
$items = json_decode($content, true);
if (!is_array($items)) exit('Hibás adatfájl.');

// Példa új elem (append): validált POST után.
$nextId = $items ? max(array_column($items, 'id')) + 1 : 1;
$items[] = ['id' => $nextId, 'title' => $title];
if (file_put_contents($file, json_encode(array_values($items), JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE | JSON_THROW_ON_ERROR), LOCK_EX) === false) {
    exit('A fájl nem írható.');
}
```

Törlés: `$items = array_values(array_filter($items, fn($item) => (int)$item['id'] !== $id));` majd fájlba írás. Szerkesztés: index szerint vagy `foreach ($items as &$item)` módosítással (utána `unset($item);`), majd újramentés.

Ez egyszerű, egymás utáni kérésekhez alkalmas fájlos megoldás. A `LOCK_EX` csak az írást zárja, önmagában nem teszi atomi műveletté a teljes beolvasás–módosítás–mentés folyamatot. A mintazh 3. feladata kifejezetten SQLite-ot kér, tehát ott az adatbázist használd!

### P4.2 – Session (kosár, bejelentkezett felhasználó, flash üzenet)

```php
session_start(); // minden HTML/echo előtt, minden érintett oldalon
$_SESSION['user'] = 'Anna';
$user = $_SESSION['user'] ?? null;
$_SESSION['visits'] = ($_SESSION['visits'] ?? 0) + 1;
unset($_SESSION['user']); // egy kulcs törlése
```

Kosár ID-lista: `$_SESSION['cart'][] = $id;` (a session_start után). Több kérés között megmarad, de nem tartós, minden böngészőben közös adatbázis.

Flash üzenet (POST után, egyszer látszik):

```php
// Mentéskor (session_start után)
$_SESSION['flash'] = 'Sikeres mentés!';
header('Location: index.php');
exit;
```

```php
// Az átirányítás céloldalán, session_start után
$flash = $_SESSION['flash'] ?? '';
unset($_SESSION['flash']);
```

```php
<?php if ($flash !== ''): ?><p><?= e($flash) ?></p><?php endif; ?>
```

### P4.3 – Egyszerű login / logout minta (ha van users tábla)

Példa előre hash-elt `users(id, email, password_hash)` adatokkal. Regisztrációnál `password_hash($password, PASSWORD_DEFAULT)` mentendő; soha ne tárolj sima jelszót.

```php
session_start();
$error = '';
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $email = is_string($_POST['email'] ?? null) ? $_POST['email'] : '';
    $password = is_string($_POST['password'] ?? null) ? $_POST['password'] : '';
    $user = $db->query('SELECT * FROM users WHERE email = :email', ['email'=>$email])[0] ?? null;
    if ($user !== null && password_verify($password, $user['password_hash'])) {
        session_regenerate_id(true);
        $_SESSION['user_id'] = (int)$user['id'];
        header('Location: index.php');
        exit;
    }
    $error = 'Hibás bejelentkezési adatok!';
}
```

Védett oldal elején (a `session_start()` után):

```php
if (!isset($_SESSION['user_id'])) {
    header('Location: login.php');
    exit;
}
```

Logout PHP oldal: session_start után `$_SESSION = []; session_destroy(); header('Location: login.php'); exit;`. Éles alkalmazásban a session cookie-t is törölni kell, a módosító kéréseket CSRF-védelemmel és minden műveletet jogosultság-ellenőrzéssel kell védeni.

### P4.4 – Cookie (kis kliensoldali preferencia)

```php
setcookie('theme', 'dark', time() + 86400, '/'); // HTML előtt
$theme = $_COOKIE['theme'] ?? 'light';          // a következő kéréstől érhető el
setcookie('theme', '', time() - 3600, '/');     // törlés, azonos path
```

Cookie böngészőben, session szerveren (tipikusan cookie-s session azonosítóval), DB tartós közös tároló. A cookie az ügyfél által módosítható, ezért ne bízz benne jogosultság vagy adatvalidáció céljából.

---

## P5 – Gyors hibakeresés, redirect, változók és biztonság

### P5.1 – Redirect / Post-Redirect-Get (dupla INSERT elkerülése)

```php
// POST feldolgozás -> sikeres mentés után, HTML előtt:
header('Location: index.php');
exit;
// vagy: header('Location: movie.php?id=' . $id); exit;
```

Átirányítás után GET tölti újra az adatokat; frissítés nem ismétli meg az INSERT-et. Hiba esetén ne irányíts át, hanem jelenítsd meg a formot a korábbi adatokkal. `header()` és `session_start()` előtt ne legyen HTML, echo, BOM vagy más kimenet.

### P5.2 – Gyakori hibák: gyors ellenőrzőlista

| Tünet | Valószínű ok / megoldás |
|---|---|
| `Undefined array key` | `$_POST['x'] ?? ''`, `$_GET['id'] ?? ''`; ellenőrizd a kulcs nevét |
| `foreach() argument must be of type array` | `is_array(...)` vagy `json_decode(..., true)`; hiányzó checkbox → `[]` |
| Nem jelenik meg a checkbox | `name="commercials[]"`, dinamikus `value`, megfelelő foreach |
| Mindegyik checkbox be van jelölve | `checked="false"` is igaz; feltételesen írd ki `checked`-et vagy semmit |
| A korábban kijelöltek nem checked-ek | string/int eltérés; normalizálás és szigorú `in_array` |
| `Cannot modify header information` | a redirect vagy session előtt már volt kimenet |
| SELECT eredményből hiányzó id/title | `$db->query()` sorok tömbje, egy rekordhoz `[0] ?? null` |
| SQL syntax / column not found | tábla/oszlopnév és placeholder ellenőrzése a setup sémájában |
| Az új rekord csak frissítés után látszik | SELECT az INSERT előtt fut; SELECT később vagy redirect |
| Frissítés új rekordot hoz létre | sikeres POST után PRG redirect |
| Minden rekord módosult vagy törlődött | hiányzik `WHERE id = :id` |
| Üres listán nincs fallback | szűrés UTÁN vizsgáld a találatok számát; filmenként új flag |
| A 0 vagy az első találat elveszett | `empty('0')`, `== false`, `if (strpos(...))` helyett szigorú összehasonlítás |
| HTML kód jelenik meg vagy befut a felhasználótól | `htmlspecialchars` kiíráskor, nem a tároláskor |
| Érvényes checkbox-lista a DB-ben JSON objektum lett | `json_encode(array_values($ids))` |

Helyi hibakeresés (ne maradjon a végleges HTML-ben):

```php
// Csak fejlesztés közben; redirect előtt kimenetet okozhat!
var_dump($_GET, $_POST);
print_r($movies);
// Lokális PHP hibák megjelenítése (éles oldalon ne):
error_reporting(E_ALL);
ini_set('display_errors', '1');
```

Parancssor az aktuális feladat mappájában (ha van PHP CLI és a megfelelő SQLite driver):

```bash
php -l index.php
php -l movie.php
php -S localhost:8000
```

Ezután `http://localhost:8000/`. A `setup.php` a mintazh-ban minden adatot resetel, csak akkor használd, ha vissza akarod állítani a kiindulást. SQLite esetén a megfelelő mappának írhatónak kell lennie.

### P5.3 – Vizsgán: milyen sorrendben oldjam meg?

1. Ellenőrizd a kapott adatfájlt / setupot: változó, kulcs, tábla és oszlopnevek.
2. Olvasd be a GET/POST-ot, alapértékekkel; szükség esetén validáld.
3. Építsd fel a PHP változókat és SELECT-eket, vagy POST esetén ments paraméterezett SQL-lel.
4. A HTML-ben egy mintapéldányt alakíts `foreach` sablonná; a hardcoded elemeket töröld.
5. Szűrés után ellenőrizd a 0 találatot; formnál `value`, `selected` és `checked`.
6. Teszteld: üres / hibás / jó adat; nulla checkbox; első/utolsó rekord; újratöltés; megváltozott dátum.

A konkrét mintazh a felhasználó által megadott skeletonokra és sémára épül. A II. rész témái gyakorlási javaslatok ugyanazon PHP-szinthez, nem garantált valódi vizsgafeladatok. Éles webalkalmazáshoz további jogosultságkezelés, CSRF-védelem és más biztonsági intézkedések is szükségesek; a segédlet a vizsgafeladatokra koncentrál.
