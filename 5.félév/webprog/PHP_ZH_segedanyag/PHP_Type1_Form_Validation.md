# TYPE 1 – Form Data Validation (PHP ZH)

**Ctrl+F:** keresőkód vagy kulcsszó. A0 közös alap, A1–A14 rövid receptek, B1 teljes mintamegoldás, B2–B3 csak új részek. A skeleton `name`, `id`, `class` értékeit tartsd meg.

| Keresőkód | Részfeladat |
|---|---|
| A0 | GET, POST, közös PHP blokk |
| A1 | Kötelező mező (required) |
| A2 | Karakterhossz (length) |
| A3 | Legalább két szó (fullname) |
| A4 | Email |
| A5 | Megengedett értékek (whitelist) |
| A6 | Egész szám, pozitív, min/max |
| A7 | Regex, pontos formátum |
| A8 | Hibaüzenet, piros hiba |
| A9 | Állapottartás, value/selected/checked |
| A10 | Checkbox, több kijelölés |
| A11 | Success csak hibátlan beküldésnél |
| A12 | Számított eredmény |
| A13 | Egyéb: float, dátum, URL, jelszó, egyediség |
| A14 | Több form, action, redirect |
| B1 / B2 / B3 | Jegyvásárlás / telefon / munkabér |

# A. RÉSZFELADATOK – KÓDSABLONOK

## A0 – Közös alap: a fájl elejére

Másold a meglévő PHP blokkba, a recepteket pedig utána, még HTML előtt. A HTML-mintákat a mezőkhöz tedd.

```php
<?php
$data = $_POST; // Beküldött mezők tömbje (GET-nél $_GET).
$submitted = $_SERVER['REQUEST_METHOD'] === 'POST'; // Történt beküldés?
$errors = []; // Hibák, pl. $errors['email']='Hibás!'

function field(array $data, string $key): string { // Mező beolvasása.
    $v = $data[$key] ?? ''; // Ha hiányzik a kulcs, üres string.
    return is_string($v) ? $v : ''; // Tömb helyett csak stringet engedünk.
}
function e($v): string { // HTML biztonságos kiírása.
    return htmlspecialchars((string)$v, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
// IDE a szükséges validációk (A1–A14).
?>
```

`field($data,'email')` egyszerűbb `$_POST['email'] ?? ''` helyett; külön ellenőrzi a típust is. `e()` HTML-jeleket kódol: (string) szöveggé alakít, ENT_QUOTES mindkét idézőjelet kezeli, ENT_SUBSTITUTE hibás UTF-8-at helyettesít.

**Ha hidden form-submitted van, $submitted helyett:**

```php
$submitted = $_SERVER['REQUEST_METHOD']==='POST' && isset($_POST['form-submitted']);
```

**GET esetén az első két sor helyett:**

```php
$data = $_GET;
$submitted = $_GET !== [];
```

GET form: `method="get"`; hidden `name="form-submitted" value="1"` jelzi az üres beküldést is. Több formnál saját jelölő. PHP kulcs: HTML **name**, nem id. HTML required/min/max nem helyettesíti a PHP validációt. `novalidate` kikapcsolja böngészős ellenőrzést.

## A1 – Required / Kötelező mező

```php
$job_title = field($data,'job_title');
if ($submitted && trim($job_title)==='') $errors['job_title']='Kötelező!';
```

Több mező: B1 compact+foreach. `empty('0')` igaz, ezért `trim(...) === ''`. `isset` az üres stringet is megtalálja. Új hibánál `!isset($errors['mező'])`, ha a korábbi hiba ne vesszen el.

## A2 – Length / Minimum, maximum, pontos karakterhossz

```php
$name = field($data,'name');
if ($submitted) {
    if (trim($name)==='') $errors['name']='Kötelező!';
    elseif (preg_match_all('/./us',trim($name))<3) $errors['name']='Legalább 3 karakter!';
}
```

`strlen($v)` ASCII/bájthossz; minimum `<3`, maximum `>30`, pontos `!==19`. Ékezeteshez `mb_strlen($v,'UTF-8')` (ha van mbstring) vagy `preg_match_all('/./us',$v)` (UTF-8 karakterek, hibás UTF-8-nál false). Tömbhöz count.

## A3 – Words / Teljes név legalább két szóból

```php
$fullname = field($data,'fullname');
if ($submitted) {
    $words = preg_split('/[\s\p{Z}]+/u', trim($fullname), -1, PREG_SPLIT_NO_EMPTY);
    if (trim($fullname) === '') $errors['fullname'] = 'Kötelező!';
    elseif ($words === false || count($words) < 2) $errors['fullname'] = 'Legalább két szó!';
}
```

`preg_split` whitespace mentén darabol, az üres részeket nem számoljuk. `Kiss` hibás, `Kiss   Anna` jó. Két szóhoz a puszta szóközkeresés nem elég.

## A4 – Email / FILTER_VALIDATE_EMAIL

```php
$email = field($data,'email');
if ($submitted) {
    if (trim($email) === '') $errors['email'] = 'Kötelező!';
    elseif (filter_var(trim($email), FILTER_VALIDATE_EMAIL) === false) $errors['email'] = 'Hibás e-mail!';
}
```

Csak formátumot ellenőriz, nem a cím létezését.

## A5 – Whitelist / Megengedett értékek

```php
$payment = field($data,'payment');
if ($submitted) {
    if (trim($payment)==='') $errors['payment']='Kötelező!';
    elseif (!in_array($payment,['cash','card'],true)) $errors['payment']='Csak cash vagy card!';
}
```

`true` = strict típus. HTML value-kat vizsgálj! Az engedélyezett listát cseréld a feladat szerint.

## A6 – Integer / Pozitív egész szám, min/max

```php
$tickets = field($data,'tickets');
$n = filter_var(trim($tickets),FILTER_VALIDATE_INT);
if ($submitted) {
    if (trim($tickets)==='') $errors['tickets']='Kötelező!';
    elseif ($n===false) $errors['tickets']='Egész szám!';
    elseif ($n<=0) $errors['tickets']='Pozitív legyen!';
    elseif ($n>10) $errors['tickets']='Maximum 10!';
}
```

Rövid intervallum:

```php
$n = filter_var(trim($tickets),FILTER_VALIDATE_INT,['options'=>['min_range'=>1,'max_range'=>10]]);
if ($submitted && $n===false) $errors['tickets']='1–10 közötti egész!';
```

Határok beleértve. >200000: hibás `<=200000`, vagy min_range=200001. Nem negatív: hibás `<0`. `is_numeric` törtet is elfogad, intval levágja! `=== false` (0 lehet valid). Eredeti string formhoz, `$n` számításhoz. Vezető nullás számjegysorhoz regex.

## A7 – Regex / Pontos formátum és hossz

Csak mesterséges vizsgatesztadathoz:

```php
$cardnumber = field($data,'cardnumber');
if ($submitted) {
    if (trim($cardnumber)==='') $errors['cardnumber']='Kötelező!';
    elseif (strlen($cardnumber)!==19) $errors['cardnumber']='19 karakter!';
    elseif (preg_match('/\A[0-9]{4}-[0-9]{4}-[0-9]{4}-[0-9]{4}\z/',$cardnumber)!==1) $errors['cardnumber']='Hibás formátum!';
}
```

| Minta | Jelentés |
|---|---|
| `/\A[0-9]{6}\z/` | 6 számjegy (4-hez {4}) |
| `/\A[0-9]+\z/` | Legalább 1 számjegy |
| `/\A[a-zA-Z0-9_]+\z/` | ASCII betű, szám, _ |
| `/\A[A-Z]{2}-[0-9]{3}\z/` | 2 nagybetű + kötőjel + 3 számjegy |

`\A` eleje, `\z` vége, `preg_match(...) !== 1` hiba. `ctype_digit($v)` csak számjegyekre. Valódi kártyaadatot ne gyűjts/naplózz.

## A8 – Errors / Mező melletti vagy közös hibaüzenet

```php
<input name="email" value="<?= e($email) ?>">
<?php if (isset($errors['email'])): ?>
  <div class="error"><?= e($errors['email']) ?></div>
<?php endif; ?>
```

CSS: `.error { color: red; }`. Skeleton placeholder hibákat töröld. Ha közös lista is megengedett:

```php
<?php if ($errors): ?><ul class="error">
<?php foreach ($errors as $error): ?><li><?= e($error) ?></li><?php endforeach; ?>
</ul><?php endif; ?>
```

## A9 – Sticky / Állapottartás: value, selected, checked

Beolvasás az if előtt, session nem kell.

```php
<input name="name" value="<?= e($name) ?>">
<input name="tickets" type="number" value="<?= e($tickets) ?>">
<textarea name="comment"><?= e($comment) ?></textarea>
```

Select (fix opciók):

```php
<select name="payment">
<option value="">Válassz!</option>
<option value="cash" <?= $payment==='cash' ? 'selected' : '' ?>>Cash</option>
<option value="card" <?= $payment==='card' ? 'selected' : '' ?>>Card</option>
</select>
```

Dinamikus select, `$options=['a'=>'A típus','b'=>'B típus']; $type=field($data,'type');`:

```php
<select name="type"><option value="">Válassz!</option>
<?php foreach ($options as $v=>$label): ?>
<option value="<?= e($v) ?>" <?= $type===(string)$v ? 'selected' : '' ?>><?= e($label) ?></option>
<?php endforeach; ?></select>
```

Radio (`$type`):

```php
<input type="radio" name="type" value="a" <?= $type==='a' ? 'checked' : '' ?>>A
<input type="radio" name="type" value="b" <?= $type==='b' ? 'checked' : '' ?>>B
```

Hamisnál attribútum hiányozzon: checked="false" is kijelöl! Number/date típus nem mutat hibás formátumú értéket; ha megengedett, text/inputmode=numeric. Ismeretlen select értékhez nincs opció. Jelszót ne írj vissza.

## A10 – Checkbox / Egy vagy több checkbox

```php
$tax_free = isset($data['tax_free']) && is_string($data['tax_free']);
// Konkrét value="1" esetén: $tax_free = ($data['tax_free'] ?? '')==='1';
```

```php
<input type="checkbox" name="tax_free" value="1" <?= $tax_free ? 'checked' : '' ?>> SZJA-mentesség
```

Üres checkboxot nem küldi, value nélkül `on`. Kötelező elfogadás: `if ($submitted && ($data['agree'] ?? '')!=='yes') $errors['agree']='Kötelező!';` (`value="yes"`).

Több checkbox (`tags[]`), 1–3 különböző érvényes érték:

```php
$allowed=['php','js','html','css'];
$raw=$data['tags'] ?? [];
$selected=[];
if ($submitted) {
    if (!is_array($raw)) $errors['tags']='Hibás lista!';
    else {
        foreach ($raw as $tag) {
            if (!in_array($tag,$allowed,true)) $errors['tags']='Ismeretlen elem!';
            else $selected[]=$tag;
        }
        $selected=array_values(array_unique($selected));
        if (!isset($errors['tags']) && (count($selected)<1 || count($selected)>3)) $errors['tags']='1–3 elem!';
    }
}
```

```php
<?php foreach ($allowed as $tag): ?>
<input type="checkbox" name="tags[]" value="<?= e($tag) ?>" <?= in_array($tag,$selected,true) ? 'checked' : '' ?>><?= e($tag) ?>
<?php endforeach; ?>
```

`name="tags[]"` → tömb, kijelölés nélkül `?? []`. Multiple select: `name="tags[]" multiple`, option + `selected`.

## A11 – Success / Sikerelem csak jó beküldésnél

PHP-ban a validációk UTÁN:

```php
$success = $submitted && empty($errors);
```

HTML-ben az eredeti feltétel nélküli success div helyére:

```php
<?php if ($success): ?>
  <div id="success">Sikeres beküldés!</div>
<?php endif; ?>
```

Első megnyitásnál nincs success, hiába üres az errors. Hibás beküldésnél se legyen a generált HTML-ben (nem elég CSS-sel elrejteni).

## A12 – Calculation / Számított eredmény

```php
$net_income = null;
if ($submitted && empty($errors)) $net_income = $gross * ($tax_free ? 0.815 : 0.665);
```

```php
<?php if ($net_income !== null): ?>
<div id="result">Nettó: <?= e($net_income) ?> Ft</div>
<?php endif; ?>
```

A6 validált `$gross`, A10 checkbox; feladat szerinti arány. Formázás: `number_format($net_income,2,',',' ')`.

## A13 – Extra / További validációs példák

### Float / tizedes, tartomány

```php
$price = field($data,'price');
$n = filter_var(trim($price),FILTER_VALIDATE_FLOAT);
if ($submitted && ($n===false || !is_finite($n) || $n<=0 || $n>10000)) $errors['price']='Pozitív szám, max 10000!';
```

`type=number step=any`. Tizedesvessző (ha kéri): `str_replace(',','.',$price)`.

### Dátum (YYYY-MM-DD), múltbeli dátum tiltása

```php
$date = field($data,'date');
if ($submitted) {
    $d = preg_match('/\A[0-9]{4}-[0-9]{2}-[0-9]{2}\z/',$date)===1
        ? DateTimeImmutable::createFromFormat('!Y-m-d',$date) : false;
    if ($d===false || $d->format('Y-m-d')!==$date) $errors['date']='Hibás dátum!';
    elseif ($d < new DateTimeImmutable('today')) $errors['date']='Nem lehet múltbeli!';
}
```

Visszaformázás: febr. 30 hibás. Szigorúan jövő: `<= today`; beégetett dátumot használj, ha adott.

### URL, jelszóegyezés, opcionális, egyediség

```php
$url = field($data,'url');
if ($submitted && (filter_var($url,FILTER_VALIDATE_URL)===false || !in_array(strtolower((string)parse_url($url,PHP_URL_SCHEME)),['http','https'],true))) $errors['url']='Hibás URL!';
```

```php
$password=field($data,'password'); $confirmation=field($data,'confirmation');
if ($submitted && $password!==$confirmation) $errors['confirmation']='Nem egyeznek!';
```

Minimum hossz: A2. Ne trim-elj jelszót, ne írd vissza. Két validált szám között: `if ($submitted && $min!==false && $max!==false && $min>$max) $errors['max']='Maximum >= minimum!';` (min/max A6 szerint).

Opcionális email: üres megengedett, de kitöltve formailag valid:

```php
$email=field($data,'email');
if ($submitted && ((isset($data['email'])&&!is_string($data['email'])) || (trim($email)!=='' && filter_var(trim($email),FILTER_VALIDATE_EMAIL)===false))) $errors['email']='Hibás email!';
```

DB egyedi cím (Db kapcsolattal):

```php
$title=field($data,'title');
if ($submitted && count($db->query('SELECT id FROM movies WHERE title=:t',['t'=>trim($title)]))>0) $errors['title']='Már létezik!';
```

Szerkesztésnél AND id<>:id, UNIQUE constraint (Type 3).

## A14 – Actions / Több űrlap, action, sikeres mentés / redirect

```html
<input type="hidden" name="action" value="add">
```

```php
if ($_SERVER['REQUEST_METHOD']==='POST') {
    switch ($_POST['action'] ?? '') {
        case 'add': /* INSERT */ break;
        case 'delete': /* DELETE */ break;
        case 'edit': /* UPDATE */ break;
    }
}
```

Csak az adott műveletet validáld. Sikeres DB mentés után `header('Location: index.php'); exit;` (PRG), még HTML előtt. Hibánál ne redirectelj. Success-div-es egyszerű validációnál (EG1/2) nem kell redirect, A11.

---

# B. MINTAFELADATOK

B1 teljes megoldás, önállóan használható (A0-t nem kell még egyszer bemásolni). B2–B3 csak az ettől eltérő részek; a közös required/email/whitelist, hibák, állapottartás és success ugyanaz.

## B1 – Ticket / Jegyvásárló űrlap – POST (EG1, 8 pont)

| Részfeladat | Megoldás |
|---|---|
| a (2p) | Minden mező kötelező, `trim(...) === ''` |
| b (1p) | Minimum 3 karakter |
| c (1p) | FILTER_VALIDATE_EMAIL |
| d (1p) | Egész, 1–10 |
| e (1p) | cash/card whitelist |
| f (2p) | value, selected, hibák, feltételes #success |

**A csatolt index.php legelején a PHP blokk helyére:**

```php
<?php
function e($v): string {
    return htmlspecialchars((string)$v, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
function field(array $data, string $key): string {
    $v = $data[$key] ?? '';
    return is_string($v) ? $v : '';
}
$submitted = $_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['form-submitted']);
$errors = [];
$name = field($_POST, 'name');
$email = field($_POST, 'email');
$tickets = field($_POST, 'tickets');
$payment = field($_POST, 'payment');

if ($submitted) {
    // a. Minden mező kötelező
    foreach (compact('name', 'email', 'tickets', 'payment') as $key => $value) {
        if (trim($value) === '') $errors[$key] = 'A mező megadása kötelező!';
    }

    // b. Név legalább 3 karakter
    if (!isset($errors['name']) && preg_match_all('/./us', trim($name)) < 3) {
        $errors['name'] = 'A név legalább 3 karakter legyen!';
    }

    // c. Email
    if (!isset($errors['email']) && filter_var(trim($email), FILTER_VALIDATE_EMAIL) === false) {
        $errors['email'] = 'Érvénytelen e-mail cím!';
    }

    // d. Pozitív egész, max 10
    if (!isset($errors['tickets'])) {
        $n = filter_var(trim($tickets), FILTER_VALIDATE_INT);
        if ($n === false) $errors['tickets'] = 'Egész szám szükséges!';
        elseif ($n <= 0) $errors['tickets'] = 'Pozitív jegyszám szükséges!';
        elseif ($n > 10) $errors['tickets'] = 'Maximum 10 jegy vásárolható!';
    }

    // e. Fizetés
    if (!isset($errors['payment']) && !in_array($payment, ['cash', 'card'], true)) {
        $errors['payment'] = 'Csak cash vagy card választható!';
    }
}
// f. Csak elküldött, hibátlan form
$success = $submitted && empty($errors);
?>
```

**A skeleton eredeti booking-form helyére**, a többi HTML és az összes tesztgomb marad. A meglévő class és id értékek megmaradnak.

```php
<form method="post" class="booking-form" novalidate>
  <input type="hidden" name="form-submitted" value="1" />

  <label for="name">Név / Name</label>
  <input id="name" name="name" type="text" value="<?= e($name) ?>" />
  <?php if (isset($errors['name'])): ?><div class="error"><?= e($errors['name']) ?></div><?php endif; ?>

  <label for="email">E-mail</label>
  <input id="email" name="email" type="text" value="<?= e($email) ?>" />
  <?php if (isset($errors['email'])): ?><div class="error"><?= e($errors['email']) ?></div><?php endif; ?>

  <label for="tickets">Jegyek száma / Number of tickets</label>
  <input id="tickets" name="tickets" type="number" min="1" max="10" value="<?= e($tickets) ?>" />
  <?php if (isset($errors['tickets'])): ?><div class="error"><?= e($errors['tickets']) ?></div><?php endif; ?>

  <label for="payment">Fizetési mód / Payment method</label>
  <select id="payment" name="payment">
    <option value="">- Válassz / Choose -</option>
    <option value="cash" <?= $payment === 'cash' ? 'selected' : '' ?>>Cash</option>
    <option value="card" <?= $payment === 'card' ? 'selected' : '' ?>>Card</option>
  </select>
  <?php if (isset($errors['payment'])): ?><div class="error"><?= e($errors['payment']) ?></div><?php endif; ?>

  <button type="submit">Jegyvásárlás / Submit booking</button>
</form>

<?php if ($success): ?>
  <div id="success">Sikeres jegyvásárlás! / Booking successful!</div>
<?php endif; ?>
```

Töröld a régi feltétel nélküli `#success` és az üres mintahibákat tartalmazó `ul.error` elemeket, mert itt már mezőnként írjuk ki a hibákat. Alternatív közös lista: A8. A kapott tesztformok mind `form-submitted=1`-et küldenek; a fenti PHP ehhez igazodik.

**Önellenőrzés:** első GET → sem error, sem success; valid POST → success; minden hiányzik → 4 hiba; `Jo`, `bademail`, `abc`, `-3`, `2.5`, `11`, `bitcoin` → a megfelelő hiba, nincs success. `1` és `10` jó jegyszám; `0` rossz. Egyéb mezők értékei megmaradnak.

## B2 – Telefonos formátumteszt – csak eltérések B1-től

POST, ugyanaz a compact kötelezőmező-ellenőrzés, email, hiba, state és success. Az A0/A1 szerinti mezők: fullname, email, colour, cardnumber; hidden marker csak ha a skeletonban van.

- **fullname:** A3 két szó (name hossz helyett).
- **colour:** A5, `['black','white','gold','pink','blue']` (payment helyett).
- **cardnumber:** A7 teljes hossz + regex blokk (tickets helyett). Csak szintetikus tesztérték: `0000-0000-0000-0000`.

A megadott három recept külön kódja fent található, a HTML value/selected/checked A9 szerint az új mezőnevekkel. A7 a pontos hosszra és formátumra külön hibát ad.

## B3 – Munkabér – csak GET, új határ, számítás

A0 GET változata, form `method="get"`. `fullname` A3, `job_title` A1, `department` A5 (skeleton három tényleges value-ja, nem ismert). B1-hez hasonló piros hiba + állapottartás. Új rész:

```php
$gross_income=field($data,'gross_income');
$tax_free=isset($data['tax_free']) && is_string($data['tax_free']);
$gross=filter_var(trim($gross_income),FILTER_VALIDATE_INT);
if ($submitted) {
    if (trim($gross_income)==='') $errors['gross_income']='Kötelező!';
    elseif ($gross===false) $errors['gross_income']='Egész szám kell!';
    elseif ($gross<=200000) $errors['gross_income']='200000-nél nagyobb!';
}
// Minden mező ellenőrzése UTÁN: A12 számítása.
$net_income=null;
if ($submitted && empty($errors)) $net_income=$gross*($tax_free ? 0.815 : 0.665);
```

Checkbox HTML A10, eredmény A12. 200000 hibás, 200001 jó, 300000 → 199500 vagy 244500. Hibás bármely mezőnél nincs eredmény.

---

# C. Gyors ellenőrzés

- Első oldalbetöltés: nincs hiba, nincs success/eredmény. Hibás beküldés: pontos hiba, többi érték megmarad. Jó beküldés: success/eredmény.
- `Undefined array key`: `?? ''`, checkbox tömb `?? []`.
- `empty('0')` igaz; számfilter `=== false` ellenőrzés; `checked="false"` hibás.
- POST/GET és HTML `name` egyezzen. Ha redirect/session_start kell, HTML előtt.
- `php -l index.php`, `php -S localhost:8000` (ha telepítve); debug `var_dump($errors,$submitted)` (utána töröld).
