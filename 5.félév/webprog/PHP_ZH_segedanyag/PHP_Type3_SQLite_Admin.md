# TYPE 3 – Simple, persistent admin site with SQLite (PHP ZH)

PHP 8+ • SQLite • `Db` / PDO • CRUD • GET/POST • checkbox • JSON • perzisztencia

**Ctrl+F:** keresőkód/kulcsszó. A0 alap, A1–A16 receptek, B teljes mintazh. Skeleton mezők, ID/class maradjanak!

## Gyors kereső

| Feladattípus | Keresőkód |
|---|---|
| SQLite kapcsolat, Db, query, execute, setup | A0 – DB |
| SELECT valamennyi rekord, dinamikus lista/tábla, link | A1 – List |
| Checkbox lista, value, select, radio | A2 – Options |
| POST azonosítás, kötelező cím, pozitív egész hossz, state | A3 – POST |
| INSERT, új rekord és új ID | A4 – Insert |
| Több checkbox, `commercials[]`, JSON encode/decode, CSV | A5 – JSON |
| GET id, részletező oldal, egy rekord, 404 | A6 – Detail |
| Korábbi kijelölések checked, selected | A7 – Checked |
| UPDATE csak reklámlista, teljes felülírás | A8 – Update JSON |
| UPDATE cím/hossz, törlés, DELETE | A9 – Edit/Delete |
| Redirect, PRG, több form, hidden action | A10 – Redirect |
| SELECT szűrés, keresés, WHERE, LIKE, ORDER BY, LIMIT | A11 – Search |
| COUNT/SUM/AVG/MIN/MAX, DISTINCT/GROUP BY | A12 – Stats |
| JSON ID-ból címek, szűrés kapcsolódó id alapján | A13 – Relations |
| JOIN, kapcsolótábla, tranzakció | A14 – Join |
| Nyers PDO, prepare, fetchAll, fetch | A15 – PDO |
| JSON fájl, session, cookie, login, jogosultság | A16 – Storage |
| Film admin teljes: index.php (a–d), movie.php (e–h) | B1 / B2 |
| Gyakori hibák, tesztek | C – Debug |

---

# A. RÉSZFELADATOK SZERINTI SABLONOK

## A0 – DB / SQLite adatbázis, Db osztály, perzisztencia

PHP elején (a meglévő kapcsolatot ne duplikáld):

```php
<?php
require_once 'db.class.php';
use Webprogramming\Db;
$db = new Db('sqlite:./cinema.db');
function e($v): string {
    return htmlspecialchars((string)$v, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
function textField(array $data, string $key): string {
    $v = $data[$key] ?? '';
    return is_string($v) ? $v : '';
}
?>
```

Ha útvonalhibás: `new Db('sqlite:' . __DIR__ . '/cinema.db')`. Sémák a tényleges DB-ben:

```sql
CREATE TABLE movies (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, duration INTEGER NOT NULL, commercials TEXT NOT NULL);
CREATE TABLE commercials (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL);
```

3 film, 4 reklám. Film 1 reklámja `[1,2]`. `commercials` JSON string; üres `[]`. **Setup DROP/CREATE reset, ne futtasd mentéskor!** Új tábla csak ha kérik (`CREATE TABLE IF NOT EXISTS ...`).

| Művelet | Db |
|---|---|
| Több sor | `$rows=$db->query('SELECT * FROM movies');` |
| Egy sor | `$row=$db->query('SELECT * FROM movies WHERE id=:id',['id'=>$id])[0] ?? null;` |
| Írás | `$db->execute($sql,$params);` |
| Új id | `$id=$db->getLastInsertedId();` (INSERT után) |
| Belső PDO | `$pdo=$db->getConnection();` |

`query()` = prepare+execute+fetchAll (rekordtömb, nem egy sor); `execute()` bool, nem darabszám. SQL-hibánál kivétel. Paraméterezés SQL injection ellen:

```php
$rows = $db->query('SELECT * FROM movies WHERE title=:title', ['title'=>$title]);
// vagy $db->query('SELECT * FROM movies WHERE title=?', [$title]);
```

Placeholder csak értékhez, nem oszlopnévhez. `e()` kiíráskor HTML-escape (nem SQL-védelem).

## A1 – List / Rekordok listázása (EG1 a, e)

PHP:

```php
$movies = $db->query('SELECT * FROM movies ORDER BY id');
```

HTML lista linkkel:

```php
<ul>
<?php foreach ($movies as $movie): ?>
  <li><a href="movie.php?id=<?= (int)$movie['id'] ?>"><?= e($movie['title']) ?> (<?= (int)$movie['duration'] ?> perc / minutes)</a></li>
<?php endforeach; ?>
</ul>
```

Üres lista: `if(empty($movies)) ...`. SELECT mentés után vagy redirect. Táblázat alternatíva:

```php
<table><tr><th>Cím</th><th>Hossz</th></tr>
<?php foreach ($movies as $m): ?>
<tr><td><?= e($m['title']) ?></td><td><?= (int)$m['duration'] ?></td></tr>
<?php endforeach; ?>
</table>
```

## A2 – Options / Dinamikus checkbox lista, select, radio (EG1 b, f)

```php
$commercials = $db->query('SELECT * FROM commercials ORDER BY id');
```

```php
<?php foreach ($commercials as $c): ?>
  <label><input type="checkbox" name="commercials[]" value="<?= (int)$c['id'] ?>" /><?= (int)$c['id'] ?> - <?= e($c['title']) ?></label>
<?php endforeach; ?>
```

`value` az id! `name="commercials[]"` miatt tömb, kijelölés nélkül hiányzó kulcs (`?? []`). Egyszeres select/radio (pl. kategória):

```php
$selected = textField($_POST,'commercial'); // vagy (string)$row['commercial_id']
```

```php
<select name="commercial">
<option value="">Válassz!</option>
<?php foreach ($commercials as $c): ?>
  <option value="<?= (int)$c['id'] ?>" <?= $selected === (string)$c['id'] ? 'selected' : '' ?>><?= e($c['title']) ?></option>
<?php endforeach; ?>
</select>
```

```php
<?php foreach ($commercials as $c): ?>
<label><input type="radio" name="commercial" value="<?= (int)$c['id'] ?>" <?= $selected === (string)$c['id'] ? 'checked' : '' ?>><?= e($c['title']) ?></label>
<?php endforeach; ?>
```

Validáld: `filter_var($selected,FILTER_VALIDATE_INT)` + `in_array($id,array_map('intval',array_column($commercials,'id')),true)`.

## A3 – POST / Hidden action, kötelező cím, pozitív egész, állapottartás

```html
<form method="post">
  <input type="hidden" name="action" value="add-movie">
  <input name="title" required>
  <input name="duration" type="number" min="1" required>
  <button type="submit">Mentés</button>
</form>
```

PHP elején:

```php
$submitted = $_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'add-movie';
$title = textField($_POST,'title');
$durationRaw = textField($_POST,'duration');
$errors = [];
if ($submitted) {
    if (trim($title)==='') $errors['title']='A cím kötelező!';
    $duration = filter_var(trim($durationRaw),FILTER_VALIDATE_INT,['options'=>['min_range'=>1]]);
    if ($duration===false) $errors['duration']='Pozitív egész hossz szükséges!';
    if (!$errors) { /* INSERT (A4/A5), redirect */ }
}
```

```php
<input name="title" value="<?= e($title) ?>">
<?php if (isset($errors['title'])): ?><span class="error"><?= e($errors['title']) ?></span><?php endif; ?>
<input name="duration" type="number" value="<?= e($durationRaw) ?>">
<?php if (isset($errors['duration'])): ?><span class="error"><?= e($errors['duration']) ?></span><?php endif; ?>
```

HTML required/min megkerülhető. `FILTER_VALIDATE_INT === false` (intval nem validál). Más validáció: Type 1.

## A4 – Insert / Új rekord, INSERT és last inserted ID (EG1 c–d)

Validált POST után:

```php
$db->execute('INSERT INTO movies (title,duration,commercials) VALUES (:t,:d,:c)',
    ['t'=>trim($title),'d'=>$duration,'c'=>'[]']);
$newId = $db->getLastInsertedId();
header('Location: index.php'); exit;
```

ID automatikus, `commercials NOT NULL` miatt `[]`; d)-nél `'c'=>json_encode($ids)` (A5).

```php
$db->execute('INSERT INTO commercials (title) VALUES (:title)', ['title'=>$title]);
```

## A5 – JSON / Checkbox tömb mentése, json_encode, json_decode (EG1 d,g,h)

Rövid minta szabályos POST-ra:

```php
$ids = array_map('intval', $_POST['commercials'] ?? []); // ['1','3'] -> [1,3]
$json = json_encode(array_values($ids)); // '[1,3]' vagy '[]'
```

Robusztus változat (B1/B2-höz is, DB-ben létező ID-k):

```php
function selectedIds($raw, array $commercials): array {
    $allowed = array_map('intval', array_column($commercials, 'id'));
    $ids = [];
    foreach (is_array($raw) ? $raw : [] as $value) {
        if (!is_string($value) && !is_int($value)) continue;
        $id = filter_var($value, FILTER_VALIDATE_INT);
        if ($id !== false && in_array($id,$allowed,true)) $ids[] = $id;
    }
    return array_values(array_unique($ids));
}
```

Használat POST-kor, a reklámok SELECT-je után:

```php
$ids = selectedIds($_POST['commercials'] ?? [], $commercials);
$json = json_encode($ids);
```

Hibás/ismeretlen/duplikált id kimarad; ha külön hibát kérnek, ne ments. Nem folytonos kulcsok JSON objektumot adhatnak: array_values.

Visszaolvasás DB-ből:

```php
$savedIds = json_decode($movie['commercials'], true);
$savedIds = is_array($savedIds) ? array_map('intval',$savedIds) : [];
```

JSON szám int, POST string, PDO típusa változhat → int egységesítés. Nulla checkboxnál is `'[]'`. CSV alternatíva CSAK ha kéri a feladat:

```php
$csv = implode(',', $ids);
$savedIds = $csv === '' ? [] : array_map('intval',explode(',',$csv));
```

Mintazh setup JSON-t használ, ne keverd CSV-vel.

## A6 – Detail / Részletező oldal, GET id, egy rekord (EG1 e)

```php
<a href="movie.php?id=<?= (int)$movie['id'] ?>"><?= e($movie['title']) ?></a>
```

movie.php PHP (kapcsolat után):

```php
$id = filter_var($_GET['id'] ?? '',FILTER_VALIDATE_INT,['options'=>['min_range'=>1]]);
if ($id === false) { http_response_code(400); exit('Hibás id.'); }
$movie = $db->query('SELECT * FROM movies WHERE id=:id',['id'=>$id])[0] ?? null;
if ($movie === null) { http_response_code(404); exit('Nincs ilyen film.'); }
```

```php
<h2><?= e($movie['title']) ?></h2>
<p>Hossz / Duration: <?= (int)$movie['duration'] ?> perc / minutes</p>
```

`[0]` kell, mert sorok tömbje. String id-t ne castolj int-re; több GET paraméter: `http_build_query` + `e()`.

## A7 – Checked / Checkboxok előtöltése adatbázisból (EG1 f–g)

```php
$commercials = $db->query('SELECT * FROM commercials ORDER BY id');
$savedIds = json_decode($movie['commercials'], true);
$savedIds = is_array($savedIds) ? array_map('intval',$savedIds) : [];
```

```php
<?php foreach ($commercials as $c): ?>
<label><input type="checkbox" name="commercials[]" value="<?= (int)$c['id'] ?>"
    <?= in_array((int)$c['id'],$savedIds,true) ? 'checked' : '' ?>><?= e($c['title']) ?></label>
<?php endforeach; ?>
```

`checked="false"` is kijelöl! Hamisnál attribútum hiányozzon. Strict in_array: típus legyen egységes. Hibás POST-nál beküldött választás állapottartása (B1). Text: `value="<?= e($movie['title']) ?>"`; select/radio A2.

## A8 – Update JSON / Módosított reklámok mentése (EG1 h)

A6 `$id`, A5 `selectedIds`, SELECT `$commercials` után:

```php
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $ids=selectedIds($_POST['commercials'] ?? [],$commercials);
    $db->execute('UPDATE movies SET commercials=:c WHERE id=:id', ['c'=>json_encode($ids),'id'=>$id]);
    header('Location: movie.php?id='.$id); exit;
}
```

Teljes felülírás, nem hozzáfűzés. Ha minden checkbox törölve, `[]`; WHERE csak adott film. Redirect friss SELECT-hez.

```php
<form method="post" action="movie.php?id=<?= $id ?>">
  <!-- A7 checkboxok -->
  <button type="submit">Ment / Save</button>
</form>
```

Action nélkül is aktuális URL (id megmarad); több form: hidden action A10.

## A9 – Edit/Delete / További CRUD: név/hossz szerkesztése, törlés

### UPDATE több oszlop, állapottartás

A6 után, edit form POST, `action=edit`:

```php
$edit = $_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'edit';
$title = $edit ? textField($_POST,'title') : $movie['title'];
$durationRaw = $edit ? textField($_POST,'duration') : (string)$movie['duration'];
$error = '';
if ($edit) {
    $duration=filter_var(trim($durationRaw),FILTER_VALIDATE_INT,['options'=>['min_range'=>1]]);
    if (trim($title)==='' || $duration===false) $error='Cím és pozitív egész hossz szükséges!';
    else {
        $db->execute('UPDATE movies SET title=:t,duration=:d WHERE id=:id',['t'=>trim($title),'d'=>$duration,'id'=>$id]);
        header('Location: movie.php?id='.$id); exit;
    }
}
```

```php
<form method="post" action="movie.php?id=<?= $id ?>">
<input type="hidden" name="action" value="edit">
<input name="title" value="<?= e($title) ?>">
<input name="duration" type="number" value="<?= e($durationRaw) ?>">
<button type="submit">Mentés</button>
</form>
<?php if ($error !== ''): ?><p class="error"><?= e($error) ?></p><?php endif; ?>
```

Egyediség: `SELECT id FROM movies WHERE title=:title AND id<>:id`; valódi egyediséghez UNIQUE.

### DELETE – POST hidden id

```php
<form method="post">
<input type="hidden" name="action" value="delete">
<input type="hidden" name="id" value="<?= (int)$movie['id'] ?>">
<button type="submit">Törlés</button>
</form>
```

```php
if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'delete') {
    $id=filter_var($_POST['id'] ?? '',FILTER_VALIDATE_INT,['options'=>['min_range'=>1]]);
    if ($id===false) { http_response_code(400); exit('Hibás id.'); }
    $db->execute('DELETE FROM movies WHERE id=:id',['id'=>$id]);
    header('Location: index.php'); exit;
}
```

**UPDATE/DELETE WHERE nélkül minden sor módosul/törlődik!** Más sémánál FK/cascade. Módosítást POST-tal, ne GET-tel.

## A10 – Redirect / Post-Redirect-Get, több művelet, hidden action

```php
header('Location: index.php'); exit;
// vagy header('Location: movie.php?id='.$id); exit;
```

Sikeres POST után GET, frissítés nem ismétli INSERT-et, SELECT már friss. Header minden kimenet előtt, utána exit. Hibánál ne redirectelj. Flash: A16.

```html
<input type="hidden" name="action" value="add-movie">
```

```php
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    switch ($_POST['action'] ?? '') {
        case 'add-movie': /* INSERT */ break;
        case 'edit': /* UPDATE */ break;
        case 'delete': /* DELETE */ break;
    }
}
```

Csak az adott form mezőit validáld/műveletét futtasd. GET olvasás, POST módosítás.

## A11 – Search / SQL WHERE, LIKE, BETWEEN, ORDER BY, LIMIT, GET szűrés

```php
$movies=$db->query('SELECT id,title,duration FROM movies ORDER BY title ASC');
$movies=$db->query('SELECT * FROM movies WHERE duration BETWEEN :min AND :max',['min'=>90,'max'=>120]);
$movies=$db->query('SELECT * FROM movies ORDER BY duration DESC LIMIT 5');
$q=trim(textField($_GET,'q'));
$movies=$db->query('SELECT * FROM movies WHERE title LIKE :q ORDER BY title',['q'=>'%'.$q.'%']);
```

```php
<form method="get"><input name="q" value="<?= e($q) ?>"><button type="submit">Keres</button></form>
```

LIKE `%` tetszőleges, `_` egy karakter; szó szerintihez escape. ASCII case-insensitive, nem teljes Unicode. Több feltétel: `WHERE duration>=:min AND title LIKE :q`, `OR` vagylagos, BETWEEN határok benne vannak.

```php
$sort=$_GET['sort'] ?? 'title';
$sort=in_array($sort,['title','duration','id'],true) ? $sort : 'title';
$dir=($_GET['dir'] ?? '')==='desc' ? 'DESC' : 'ASC';
$movies=$db->query("SELECT * FROM movies ORDER BY $sort $dir");
```

Oszlopnév nem paraméter: whitelist kötelező.

## A12 – Stats / SQL COUNT/SUM/AVG/MIN/MAX, DISTINCT, GROUP BY

```php
$count=(int)$db->query('SELECT COUNT(*) AS n FROM movies')[0]['n'];
$sum=$db->query('SELECT SUM(duration) AS s FROM movies')[0]['s'];
$avg=$db->query('SELECT AVG(duration) AS a FROM movies')[0]['a'];
$max=$db->query('SELECT MAX(duration) AS m FROM movies')[0]['m'];
$min=$db->query('SELECT MIN(duration) AS m FROM movies')[0]['m'];
$longest=$db->query('SELECT * FROM movies ORDER BY duration DESC LIMIT 1')[0] ?? null;
$unique=$db->query('SELECT DISTINCT duration FROM movies');
```

```php
<p>Filmek: <?= e($count) ?></p><p>Átlag: <?= $avg !== null ? e(round($avg,2)) : '–' ?></p>
```

COUNT=0 üresnél; többi null lehet. Alias a PHP kulcsa. Másik séma:

```sql
SELECT category, COUNT(*) AS n, AVG(price) AS avg_price
FROM items GROUP BY category HAVING COUNT(*) >= 2 ORDER BY n DESC;
```

WHERE sorokat, HAVING csoportokat szűr. PHP átlag: `$v=array_column($movies,'duration'); $avg=$v ? array_sum($v)/count($v) : null;`.

## A13 – Relations / JSON ID-listából címek, szűrés

```php
$commercials=$db->query('SELECT * FROM commercials');
$byId=array_column($commercials,'title','id'); // id => cím
$decoded=json_decode($movie['commercials'],true);
$ids=is_array($decoded) ? $decoded : [];
$names=[];
foreach ($ids as $id) {
    if ((is_int($id)||is_string($id)) && isset($byId[$id])) $names[]=$byId[$id];
}
```

```php
<p><?= e(implode(', ',$names)) ?></p>
```

Szűrés reklám id-ra:

```php
$wantedId=filter_var($_GET['commercial'] ?? '',FILTER_VALIDATE_INT);
$filtered=$movies;
if ($wantedId!==false) {
    $filtered=array_filter($movies,function($m) use($wantedId) {
        $ids=json_decode($m['commercials'],true);
        return is_array($ids) && in_array($wantedId,array_map('intval',$ids),true);
    });
}
```

`array_column($commercials,null,'id')`: id => teljes rekord. SQL IN: `WHERE id IN (:id1,:id2)`; változó hossz: `implode(',',array_fill(0,count($ids),'?'))` és `query($sql,array_values($ids))`, üres lista külön. JSON string nem IN-lista.

## A14 – Join / Kapcsolótábla, idegen kulcs, tranzakció (másik feladathoz)

Csak valódi relációs táblánál, nem a JSON-os mintában. Pl. `screenings(movie_id,time)`:

```sql
SELECT m.id,m.title,s.time FROM movies m JOIN screenings s ON s.movie_id=m.id WHERE m.id=:id;
-- LEFT JOIN: film találat nélkül is marad
SELECT m.id,m.title,COUNT(s.movie_id) AS n FROM movies m LEFT JOIN screenings s ON s.movie_id=m.id GROUP BY m.id,m.title;
```

N:M `movie_commercial(movie_id,commercial_id)`:

```sql
SELECT c.id,c.title FROM commercials c JOIN movie_commercial mc ON mc.commercial_id=c.id WHERE mc.movie_id=:id;
```

Kapcsolatok felülírása egy tranzakcióban (`$ids`, `$id` validált):

```php
$pdo=$db->getConnection(); $pdo->beginTransaction();
try {
    $db->execute('DELETE FROM movie_commercial WHERE movie_id=:id',['id'=>$id]);
    foreach ($ids as $cid) $db->execute('INSERT INTO movie_commercial(movie_id,commercial_id) VALUES (:m,:c)',['m'=>$id,'c'=>$cid]);
    $pdo->commit();
} catch (Throwable $ex) {
    if ($pdo->inTransaction()) $pdo->rollBack();
    throw $ex;
}
```

Minden sikerül vagy minden visszavonódik. Üres lista: csak törlés. SQLite FK: `PRAGMA foreign_keys=ON` kapcsolatonként; cascade a sémától függ. JSON-nál egy UPDATE elég.

## A15 – PDO / Nyers PDO (Db osztály helyett)

```php
$pdo=new PDO('sqlite:'.__DIR__.'/cinema.db');
$pdo->setAttribute(PDO::ATTR_ERRMODE,PDO::ERRMODE_EXCEPTION);
$pdo->setAttribute(PDO::ATTR_DEFAULT_FETCH_MODE,PDO::FETCH_ASSOC);
// SELECT több sor
$stmt=$pdo->prepare('SELECT * FROM movies WHERE duration>=:min');
$stmt->execute(['min'=>100]); $movies=$stmt->fetchAll();
// SELECT egy sor
$stmt=$pdo->prepare('SELECT * FROM movies WHERE id=:id');
$stmt->execute(['id'=>$id]); $movie=$stmt->fetch();
if ($movie===false) { http_response_code(404); exit('Nincs ilyen film.'); }
// INSERT
$stmt=$pdo->prepare('INSERT INTO movies(title,duration,commercials) VALUES(:t,:d,:c)');
$stmt->execute(['t'=>$title,'d'=>$duration,'c'=>json_encode($ids)]);
$newId=(int)$pdo->lastInsertId();
// UPDATE
$stmt=$pdo->prepare('UPDATE movies SET commercials=:c WHERE id=:id');
$stmt->execute(['c'=>json_encode($ids),'id'=>$id]);
// DELETE
$stmt=$pdo->prepare('DELETE FROM movies WHERE id=:id');
$stmt->execute(['id'=>$id]);
```

Külön receptek, ne futtasd mindet egymás után! Validált változók. `fetchAll` tömb, `fetch` rekord vagy false. Fix SQL: `$pdo->query('SELECT * FROM movies')->fetchAll()`. Db query már fetchAll! `rowCount` írásnál, SELECT-hez COUNT(*).

## A16 – Storage / Perzisztencia: JSON fájl, session, cookie, login

Mintazh SQLite-ot kér; alábbiak másik feladathoz.

### JSON fájl

```php
$file=__DIR__.'/data.json';
$content=file_exists($file) ? file_get_contents($file) : '[]';
if ($content===false) exit('Nem olvasható fájl.');
$items=json_decode($content,true);
if (!is_array($items)) exit('Hibás JSON.');
// Validált POST után:
$nextId=$items ? max(array_column($items,'id'))+1 : 1;
$items[]=['id'=>$nextId,'title'=>$title];
if (file_put_contents($file,json_encode(array_values($items),JSON_PRETTY_PRINT|JSON_UNESCAPED_UNICODE|JSON_THROW_ON_ERROR),LOCK_EX)===false) exit('Nem írható.');
```

Törlés: `$items=array_values(array_filter($items,fn($i)=>(int)$i['id']!==$id));` + mentés. Edit: `foreach ($items as &$i) { if ((int)$i['id']===$id) {$i['title']=$title; break;} } unset($i);` + mentés. LOCK_EX csak az írást zárja, a teljes read-modify-write nem atomi.

### Session: felhasználó, kosár, flash

```php
session_start(); // HTML előtt, minden érintett oldalon
$_SESSION['user']='Anna'; $user=$_SESSION['user'] ?? null;
$_SESSION['visits']=($_SESSION['visits'] ?? 0)+1;
$_SESSION['cart'][]=$id;
unset($_SESSION['user']);
```

Session nem közös DB több böngészőnek. Flash mentés után (session_start után):

```php
$_SESSION['flash']='Sikeres mentés!'; header('Location: index.php'); exit;
```

Céloldalon session_start után:

```php
$flash=$_SESSION['flash'] ?? ''; unset($_SESSION['flash']);
```

```php
<?php if ($flash!==''): ?><p><?= e($flash) ?></p><?php endif; ?>
```

### Login / regisztráció / logout (users tábla esetén)

Séma `users(id,email,password_hash)`. Regisztrációnál `password_hash($password,PASSWORD_DEFAULT)` tárolandó.

```php
session_start(); $error='';
if ($_SERVER['REQUEST_METHOD']==='POST') {
    $email=textField($_POST,'email'); $password=textField($_POST,'password');
    $user=$db->query('SELECT * FROM users WHERE email=:email',['email'=>$email])[0] ?? null;
    if ($user!==null && password_verify($password,$user['password_hash'])) {
        session_regenerate_id(true); $_SESSION['user_id']=(int)$user['id'];
        header('Location: index.php'); exit;
    }
    $error='Hibás bejelentkezési adatok!';
}
```

Védett oldal session_start után:

```php
if (!isset($_SESSION['user_id'])) { header('Location: login.php'); exit; }
```

Logout: `session_start(); $_SESSION=[]; session_destroy(); header('Location: login.php'); exit;`. Élesben cookie törlése, POST-os logout, CSRF, jogosultság; jelszó ne kerüljön input value-ba/naplóba.

### Cookie preferencia

```php
setcookie('theme','dark',time()+86400,'/'); // HTML előtt
$theme=$_COOKIE['theme'] ?? 'light'; // következő kérés
setcookie('theme','',time()-3600,'/'); // törlés, azonos path
```

Cookie böngészőn tárolt, módosítható. Session szerveren, tipikusan cookie-s session ID-val. SQLite tartós közös fájl.

