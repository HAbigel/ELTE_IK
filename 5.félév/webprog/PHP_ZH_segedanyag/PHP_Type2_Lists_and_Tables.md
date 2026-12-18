# TYPE 2 – Creating lists/tables from given data (PHP ZH)

PHP 8+ • dinamikus HTML • tömbök • táblázat • szűrés • rendezés • statisztika

**Ctrl+F:** keresőkód / kulcsszó. A0 közös alap, A1–A14 külön receptek, B1–B4 teljes példák. A kapott mezőnevek, ID/class-ok maradjanak!

## Gyors kereső (Ctrl+F)

| Feladattípus | Keresőkód |
|---|---|
| Adatbeolvasás, foreach, PHP/HTML, escape | A0 – Basics |
| Lista, `<ul>`, `<li>`, beágyazott lista, kép, link | A1 – List |
| Táblázat, `<table>`, `th`, `tr`, `td`, dinamikus sor/oszlop | A2 – Table |
| Egyedi értékek, fejléc, `array_unique`, `array_column` | A3 – Unique |
| Rendezés, sort, usort, asort, ksort | A4 – Sort |
| Keresés, GET, feltételes szűrés, `array_filter`, continue | A5 – Filter |
| Szűrt lista üres, fallback | A6 – Empty |
| Két kulcsból cella árához keresés, pivot, index, lookup | A7 – Lookup |
| Darabszám, összeg, átlag, min, max, legnagyobb rekord | A8 – Stats |
| Dinamikus class, lowest/largest, sor színezése | A9 – Class |
| Órák, időintervallum, colspan, összevont cella | A10 – Colspan |
| Csoportosítás, gyakoriság, módusz, utolsó szó, snow | A11 – Group/Mode |
| Feltételes JS betöltése, `snow.js` | A12 – Script |
| String, tömb, JSON, map, implode, explode | A13 – Arrays |
| Dátum/idő, óra vagy perc, `get_datetime_hour` | A14 – Time |
| Filmek és vetítések teljes megoldás | B1 – Cinema |
| Szaloncukrok teljes megoldás | B2 – Candies |
| Projektmenedzsment teljes megoldás | B3 – Schedule |
| Fehér karácsony teljes megoldás | B4 – Weather |
| Gyakori hibák, tesztek | C – Debug |

---

# A. RÉSZFELADATOKHOZ SABLONOK

## A0 – Basics / Adatforrás, PHP és HTML, foreach

PHP a fájl elején (ha már szerepel a skeletonban, ne duplikáld):

```php
<?php
require_once 'data.php'; // csak ha külön fájlban kaptad az adatokat!
function e($v): string {
    return htmlspecialchars((string)$v, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}
?>
```

`require_once` csak külön adatfájlnál kell. `e()`-t egyszer definiáld; kiíráskor escape-elj.

**Tömbszerkezetek:**

```php
$items = [ ['id'=>1,'title'=>'A'], ['id'=>2,'title'=>'B'] ];
$record = $items[0];              // egy teljes rekord
$title = $record['title'];       // mező
$map = ['A'=>10, 'B'=>20];        // asszociatív tömb
foreach ($items as $item) { /* rekord */ }
foreach ($map as $key => $value) { /* kulcs és érték */ }
```

```php
<?php if ($condition): ?>
  <p><?= e($message) ?></p>
<?php else: ?>
  <p>Nincs adat</p>
<?php endif; ?>
```

`<?= $v ?>` = `<?php echo $v; ?>`. `print_r($data)` segít a kulcsok megértésében.

## A1 – List / Egyszerű, beágyazott lista, kártya, kép, link

### Egyszerű lista `ul/li`

Mintadat (ZH-n a kapott tömböt használd):

```php
$items = [ ['id'=>1,'title'=>'Film A'], ['id'=>2,'title'=>'Film B'] ];
```

HTML:

```php
<ul id="item-list">
  <?php foreach ($items as $item): ?>
    <li><?= e($item['title']) ?></li>
  <?php endforeach; ?>
</ul>
```

### Beágyazott lista, kép (EG1 b–d)

```php
<?php foreach ($movies as $movie): ?>
  <h2><?= e($movie['title']) ?></h2>
  <img src="<?= e($movie['poster']) ?>" alt="Film poszter">
  <ul><?php foreach ($movie['screenings'] as $time): ?>
    <li><?= e($time) ?></li>
  <?php endforeach; ?></ul>
<?php endforeach; ?>
```

Ha a poster már `src/...png`, ne duplázd; ha csak fájlnév, `e('src/' . $movie['poster'])`. Teljes skeleton: B1.

### Dinamikus link (részletező oldal, query paraméter)

```php
<?php foreach ($items as $item): ?>
  <li><a href="detail.php?id=<?= e(rawurlencode((string)$item['id'])) ?>"><?= e($item['title']) ?></a></li>
<?php endforeach; ?>
```

Céloldal: `$_GET['id'] ?? ''`, keresés A7. Numerikus ID: `(int)`. Több paraméter: `http_build_query(['id'=>$id,'q'=>$q])` + `e()`.

## A2 – Table / Egyszerű táblázat, dinamikus fejlécek és sorok

### Fix oszlopok, dinamikus sorok

```php
$items = [ ['name'=>'Anna','score'=>5], ['name'=>'Béla','score'=>3] ];
```

```php
<table>
  <thead><tr><th>Név</th><th>Pont</th></tr></thead>
  <tbody>
    <?php foreach ($items as $item): ?>
      <tr>
        <th scope="row"><?= e($item['name']) ?></th>
        <td><?= e($item['score']) ?></td>
      </tr>
    <?php endforeach; ?>
  </tbody>
</table>
```

`tr` sor, `th` fejléc, `td` adatcella.

### Dinamikusan generált oszlopok (tartomány vagy tömb)

```php
$hours = range(9, 16); // 9, 10, ..., 16 (mindkét határ benne van)
```

```php
<table>
  <thead><tr><th>Név</th>
    <?php foreach ($hours as $hour): ?>
      <th><?= $hour ?>:00</th>
    <?php endforeach; ?>
  </tr></thead>
  <tbody>
    <!-- sorok -->
  </tbody>
</table>
```

Ugyanez `for ($hour = 9; $hour < 17; $hour++)`. Két dinamikus dimenzió esetén külső foreach sorokra, belső foreach oszlopokra (B2).

### Üres táblázat, összesítő sor

```php
<?php if (!$items): ?>
  <tr><td colspan="2">Nincs adat</td></tr>
<?php endif; ?>
```

`colspan` = oszlopszám (pl. `count($types)+2`). Összesítő sor: `tfoot`. `rowspan="2"` két sort foglal, alatta ne generáld újra a cellát.

## A3 – Unique / Különböző értékek, fejlécek, array_unique + array_column (EG2 a–c)

Példa flat rekordtömb, pl. `$shop = [['brand'=>'A','type'=>'zselés','price'=>1200], ...]`:

```php
$types = array_values(array_unique(array_column($shop, 'type')));
$brands = array_values(array_unique(array_column($shop, 'brand')));
sort($types, SORT_STRING);
sort($brands, SORT_STRING);
```

`array_column` mezőket emel ki, `array_unique` deduplikál, `array_values` újraindexel. `sort` helyben rendez, bool-t ad vissza!

```php
<tr><th>Gyártó</th>
  <?php foreach ($types as $type): ?><th><?= e($type) ?></th><?php endforeach; ?>
</tr>
```

Kulcsokból: `$names = array_keys($data); sort($names);`. Magyar kollációhoz (intl) `Collator('hu_HU')`, nem sima SORT_STRING.

## A4 – Sort / Rendezés, sort, rsort, asort, arsort, ksort, usort

```php
sort($numbers);       // növekvő érték, újraindexel
rsort($numbers);      // csökkenő érték, újraindexel
asort($scores);       // érték szerint nő, kulcsok megmaradnak
arsort($scores);      // érték szerint csökken, kulcsok megmaradnak
ksort($scores);       // növekvő kulcs szerint
krsort($scores);      // csökkenő kulcs szerint
```

Rekordok rendezése mező szerint (feltételezve `duration` és `title` mezőt):

```php
usort($movies, fn($a, $b) => (int)$a['duration'] <=> (int)$b['duration']);
usort($movies, fn($a, $b) => (int)$b['duration'] <=> (int)$a['duration']); // csökkenő
usort($movies, fn($a, $b) => strcasecmp($a['title'], $b['title']));
// Több kulcs: előbb hossz növekvő, egyenlőségnél cím.
usort($movies, fn($a, $b) => ((int)$a['duration'] <=> (int)$b['duration'])
    ?: strcasecmp($a['title'], $b['title']));
```

`<=>` = -1/0/1. Rendezők helyben módosítanak; `usort` újraindexel. GET-rendezés:

```php
$sort = $_GET['sort'] ?? 'title';
$sort = in_array($sort, ['title','duration'], true) ? $sort : 'title';
$desc = ($_GET['dir'] ?? '') === 'desc';
usort($movies, function ($a, $b) use ($sort, $desc) {
    $cmp = $sort === 'duration' ? ((int)$a[$sort] <=> (int)$b[$sort]) : strcasecmp($a[$sort], $b[$sort]);
    return $desc ? -$cmp : $cmp;
});
```

Top N: rendezés után `$top = array_slice($movies, 0, 5);`. `array_reverse($items)` fordított sorrendben ad új tömböt.

## A5 – Filter / Szűrés, feltételes kiírás, GET keresés

### foreach + if / continue

```php
<?php foreach ($movies as $movie): ?>
  <?php if ($movie['duration'] < 90) continue; ?>
  <li><?= e($movie['title']) ?></li>
<?php endforeach; ?>
```

`continue` kihagy, `break` kilép. A `duration` példa (nem az EG1 mezője).

### array_filter – előre szűrt tömb, több feltétel

```php
$filtered = array_filter($movies, fn($m) => (int)$m['duration'] >= 90 && (int)$m['duration'] <= 120);
$filtered = array_values($filtered); // ha 0-tól indexelés vagy JSON tömb szükséges
```

Alternatíva `foreach`-csel:

```php
$filtered = [];
foreach ($movies as $movie) {
    if ((int)$movie['duration'] >= 90) $filtered[] = $movie;
}
```

`fn` automatikusan eléri a külső változókat; `function ($x) use ($limit) { return ...; }`. `&&` ÉS, `||` VAGY. Filter megtartja a kulcsokat.

### Keresőűrlap GET, részszöveg, kis-/nagybetű

```php
$q = is_string($_GET['q'] ?? null) ? trim($_GET['q']) : '';
$filtered = array_filter($movies, fn($m) => $q === '' || stripos($m['title'], $q) !== false);
```

```php
<form method="get">
  <input name="q" value="<?= e($q) ?>" placeholder="Keresés">
  <button type="submit">Keres</button>
</form>
<ul>
  <?php foreach ($filtered as $movie): ?><li><?= e($movie['title']) ?></li><?php endforeach; ?>
</ul>
```

`stripos(...) !== false` (0 is találat). Unicode: `mb_stripos($m['title'], $q, 0, 'UTF-8') !== false`. Pontos: `===`, vagy `in_array($value,$allowed,true)`.

## A6 – Empty / Üres lista szűrés után (EG1 f)

**1. `array_filter` után:** `$remaining = array_filter($movie['screenings'], fn($time) => get_datetime_hour($time) >= $current_hour);` Ha `empty($remaining)`, 1 fallback li, különben foreach. Teljes minta: B1.

**2. Megoldás – flag + continue:**

```php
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
```

Filmenként új flag; fallback csak szűrés UTÁN, egyszer!

## A7 – Lookup / Keresés ID, kombinált kulcs, pivot (EG2 d)

### Rekord lekérése egy azonosító szerint

```php
$items = [['id'=>1,'title'=>'A'], ['id'=>2,'title'=>'B']];
$indexed = array_column($items, null, 'id'); // id => teljes rekord
$item = $indexed[2] ?? null;
$ids = array_column($items, 'id');
$titles = array_column($items, 'title');
```

GET id szerinti foreach keresés, ha az ID egész szám:

```php
$id = filter_var($_GET['id'] ?? '', FILTER_VALIDATE_INT);
$found = null;
if ($id !== false) {
    foreach ($items as $item) {
        if ((int)$item['id'] === $id) { $found = $item; break; }
    }
}
```

`array_search(...) !== false` (0 is találat). String ID-t ne castolj int-re.

### Két dimenzióból érték – gyártó + típus -> ár

```php
$prices = [];
foreach ($shop as $item) {
    $prices[$item['brand']][$item['type']] = (float)$item['price'];
}
$p = $prices[$brand][$type] ?? null; // nincs ilyen kombináció -> null
```

A `$brand` és `$type` a két ciklusból érkezik:

```php
<?php foreach ($brands as $brand): ?>
  <tr><th><?= e($brand) ?></th>
    <?php foreach ($types as $type): ?>
      <td><?= e($prices[$brand][$type] ?? '–') ?></td>
    <?php endforeach; ?>
  </tr>
<?php endforeach; ?>
```

`??` nem téveszti össze a 0-t a hiánnyal. Duplikált gyártó+típus: az utolsó ár marad; ha kell, aggregálj.

## A8 – Stats / Darabszám, min/max, átlag, összeg, legnagyobb rekord

```php
$values = array_map('floatval', array_column($items, 'price'));
$count = count($values);
$sum = array_sum($values);
$avg = $count > 0 ? $sum / $count : null;
$min = $count > 0 ? min($values) : null;
$max = $count > 0 ? max($values) : null;
```

Üres tömb: min/max és osztás hibás; `array_sum([])` = 0. Ellenőrizd a mezőkulcsot.

**Csoportonkénti átlag** (A7 `$prices` térképéből):

```php
foreach ($brands as $brand) {
    $brandPrices = array_values($prices[$brand] ?? []);
    $avg = count($brandPrices) ? array_sum($brandPrices) / count($brandPrices) : null;
    // $avg az adott gyártó átlaga, nem a teljes bolt átlaga
}
```

Hiányzó ár nem 0! Kiírás: `<?= $avg === null ? '–' : e(round($avg, 2)) ?>`, vagy `number_format($avg, 2, ',', ' ')`.

**Feltételes darabszám:**

```php
$n = count(array_filter($movies, fn($m) => $m['duration'] > 120));
```

**Legnagyobb rekord, nem csak érték:**

```php
$longest = null;
foreach ($movies as $movie) {
    if ($longest === null || (int)$movie['duration'] > (int)$longest['duration']) {
        $longest = $movie;
    }
}
```

**Nested tömb összes elemszáma / értéke (EG1, EG3):**

```php
$total = 0;
foreach ($movies as $movie) $total += count($movie['screenings']);
// $tasks = [9=>2, 13=>3];
// array_sum($tasks) = 5, count($tasks) = 2 (nem ugyanaz!)
```

## A9 – Class / Feltételes stílusosztály, min/max cella, színes sor

### Globális min/max jelölése (EG2 e)

A teljes táblázathoz egyszer számítsd ki, ne gyártónként:

```php
$allPrices = array_map('floatval', array_column($shop, 'price'));
$minPrice = $allPrices ? min($allPrices) : null;
$maxPrice = $allPrices ? max($allPrices) : null;
```

Egy cellán belül `$price` szám vagy null:

```php
<?php
$classes = [];
if ($price !== null && $price === $minPrice) $classes[] = 'lowest';
if ($price !== null && $price === $maxPrice) $classes[] = 'largest';
?>
<td class="<?= e(implode(' ', $classes)) ?>"><?= e($price ?? '–') ?></td>
```

Egységes szám típus (`floatval`). Holtversenynél mind jelölve; ha min=max, mindkét class.

### Feltételes sorosztály (EG4 e)

```php
<?php $white = $snowHours >= 8 && $avg < 0; ?>
<tr class="<?= $white ? 'white' : '' ?>">
  <!-- a sor cellái -->
</tr>
```

**Dinamikus háttérszín**, a megbízható kiindulási adatból (EG3 d):

```php
<td style="background-color: <?= e($employee['color']) ?>;"></td>
```

Színt ismeretlen bemenetnél whitelist/regex-szel ellenőrizd. Több class szóközzel elválasztva.

## A10 – Colspan / Időintervallum, összefüggő cellák, while (EG3 c–d)

`[11=>3]` → 11,12,13 foglalt; 14-től szabad. 8 oszlop, 9–16. Feltétel: pozitív, nem átfedő, 17-ig tartó feladatok.

```php
<?php
$i = 9;
while ($i < 17):
  if (isset($tasks[$i]) && (int)$tasks[$i] > 0):
    $duration = min((int)$tasks[$i], 17 - $i);
?>
    <td colspan="<?= $duration ?>" style="background-color: <?= e($color) ?>;"></td>
    <?php $i += $duration; ?>
  <?php else: ?>
    <td></td>
    <?php $i++; ?>
  <?php endif; ?>
<?php endwhile; ?>
```

Colspan után `i += duration`, különben elcsúszik a táblázat. 0 időtartam végtelen ciklus; min védi a 17 órás határt.

Ha nem colspan, hanem minden órát külön cellában kell színezni:

```php
$busy = [];
foreach ($tasks as $start => $duration) {
    for ($h = $start; $h < $start + $duration; $h++) $busy[$h] = true;
}
```

```php
<?php for ($h = 9; $h < 17; $h++): ?>
  <td class="<?= isset($busy[$h]) ? 'busy' : '' ?>"></td>
<?php endfor; ?>
```

Ez nem colspan-megoldás!

## A11 – Group/Mode / Csoportosítás, gyakoriság, utolsó szó, legtöbbször előforduló

### Csoportosítás kulcs szerint (pl. nap, kategória, brand)

```php
$groups = [];
foreach ($items as $item) {
    $groups[$item['category']][] = $item;
}
foreach ($groups as $category => $group) {
    $n = count($group); // a csoport darabszáma
}
```

### String utolsó szava + gyakoriság (EG4 c)

```php
function lastWord(string $s): string {
    $words = preg_split('/\s+/u', trim($s), -1, PREG_SPLIT_NO_EMPTY);
    return $words ? (string)end($words) : '';
}
$descriptions = ['light snow', 'broken clouds', 'heavy snow'];
$words = array_map('lastWord', $descriptions); // ['snow','clouds','snow']
$counts = array_count_values($words);         // ['snow'=>2, 'clouds'=>1]
arsort($counts);                             // csökkenő gyakoriság, kulcs megmarad
$mostCommon = array_key_first($counts);       // 'snow' vagy null, ha üres
```

String/int gyakoriság. Alternatíva: `asort($counts); $keys=array_keys($counts); $mode=$keys ? end($keys) : null;`. Holtverseny: első megoldásnál első előforduló (PHP 8).

### Utolsó szövegdarab, prefix / suffix, snow előfordulások

```php
$snowHours = count(array_filter($descriptions, fn($d) => str_ends_with(trim($d), 'snow')));
```

PHP 8: `str_ends_with`, régebben `substr(trim($d),-4)==='snow'`. `str_starts_with`, `str_contains`: kezdet/bárhol. Kis-/nagybetűfüggők, szükség esetén strtolower.

## A12 – Script / Feltételes script vagy HTML elem (EG4 f)

PHP-ban a teljes adatfeldolgozás után legyen egy bool, pl. `$showSnow = $stats[25]['white'] ?? false;`. HTML végén (ha így kívánja a skeleton):

```php
<?php if ($showSnow): ?>
  <script src="snow.js"></script>
<?php endif; ?>
```

A script útvonala a skeleton szerinti legyen.

## A13 – Arrays / Tömbfüggvények, map, implode, explode, JSON, összefűzés

```php
$ids = array_map('intval', ['1','2','3']);      // [1,2,3]
$unique = array_values(array_unique($ids));     // duplikátumok törlése
$text = implode(', ', $titles);                // tömb -> string
$parts = explode(',', '1,2,3');                // string -> ['1','2','3']
$parts = array_map('trim', $parts);             // minden elemen ugyanaz
$json = json_encode($unique);                  // tömb -> JSON string
$array = json_decode($json, true);             // JSON -> PHP array (ellenőrizd is_array)
```

Map átalakít, filter kiválaszt, column mezőt emel ki. `$items[]=$newItem` hozzáadás, `unset($items[$key])` törlés. Nem folytonos kulcsú tömb JSON objektum lehet.

## A14 – Time / Dátum, óra és teljes idő összehasonlítása

```php
$current_hour = get_datetime_hour($current_datetime); // EG1 adott helper
$hour = (int) explode(':', '14:45')[0];
$hour = (int) substr('14:45', 0, 2);
```

Beégetett időpontot használj! EG1 csak órát kér: 14:59 mellett 14:10 marad. Pontos időhöz:

```php
function minutes(string $time): int {
    [$h, $m] = array_map('intval', explode(':', $time));
    return $h * 60 + $m;
}
$isLater = minutes('14:45') >= minutes('14:30');
```

Azonos napi `HH:MM` string: `$time >= '14:30'`; éjfél külön eset. Napsorszám: `for ($day=20; $day<=26; $day++)`.

```php
$today = date('Y-m-d');
$now = date('H:i');
$dt = new DateTimeImmutable('2026-06-04 14:00');
$formatted = $dt->format('m.d. H:i');
$next = $dt->modify('+30 minutes');
```

A `format('l')` angol napnevet ad; magyar naphoz külön leképezés. `sprintf('2021-12-%02d', $day)` dátumkulcs előállításához.

---

# B. A NÉGY MINTAFELADAT TELJES MEGOLDÁSI MINTÁJA

## B2 – Candies / Szaloncukrok, pivot táblázat (EG2, 8 pont)

Séma: `$shop` flat lista, pl. `['brand'=>'A','type'=>'Zselés','price'=>1200]` (price kulcsot ellenőrizd!). Páronként egy ár; hiányzó kombináció `–`, nem 0.

### PHP (a–f előkészítés)

```php
// a–c: különböző típusok és gyártók, betűrendben
$types = array_values(array_unique(array_column($shop, 'type')));
$brands = array_values(array_unique(array_column($shop, 'brand')));
sort($types, SORT_STRING);
sort($brands, SORT_STRING);

// d: gyártó+típus -> ár
$prices = [];
foreach ($shop as $item) {
    $prices[$item['brand']][$item['type']] = (float)$item['price'];
}

// e: globális minimum és maximum, nem az adott sor minimuma!
$all = [];
foreach ($prices as $brandPrices) {
    foreach ($brandPrices as $price) $all[] = $price;
}
$minPrice = $all ? min($all) : null;
$maxPrice = $all ? max($all) : null;
```

### HTML (a–f, táblázat sablon)

```php
<table>
  <thead>
    <tr>
      <th>Gyártó</th>
      <?php foreach ($types as $type): ?>
        <th><?= e($type) ?></th>
      <?php endforeach; ?>
      <th>Átlagár</th>
    </tr>
  </thead>
  <tbody>
    <?php foreach ($brands as $brand): ?>
      <tr>
        <th scope="row"><?= e($brand) ?></th>
        <?php foreach ($types as $type): ?>
          <?php
          $price = $prices[$brand][$type] ?? null;
          $classes = [];
          if ($price !== null && $price === $minPrice) $classes[] = 'lowest';
          if ($price !== null && $price === $maxPrice) $classes[] = 'largest';
          ?>
          <td class="<?= e(implode(' ', $classes)) ?>"><?= e($price ?? '–') ?></td>
        <?php endforeach; ?>
        <?php
        $brandPrices = $prices[$brand] ?? [];
        $avg = $brandPrices ? array_sum($brandPrices) / count($brandPrices) : null;
        ?>
        <td><?= $avg === null ? '–' : e(round($avg, 2)) ?></td>
      </tr>
    <?php endforeach; ?>
  </tbody>
</table>
```

a) type 2p; b) brand 1p; c) sort 1p; d) lookup 2p; e) class 1p; f) sorátlag 1p.

**Teszt:** A: 100,200 → átlag 150; B: 300,hiányzó → átlag 300. Globális 100 lowest, 300 largest.

## B3 – Schedule / Projektmenedzsment, összevont cellák (EG3, 8 pont)

**Feltételezett séma** (ellenőrizd a kapott `$data` változót):

```php
// Minta, NE írd felül vele a kapott adatot:
// $data = [
//   ['name'=>'Anna', 'color'=>'#e8a', 'tasks'=>[9=>2, 13=>3]],
//   ['name'=>'Béla', 'color'=>'#acd', 'tasks'=>[11=>3]],
// ];
```

A `color`, `tasks`, `name` kulcsokat igazítsd (pl. colour/schedule). Ha a név külső kulcs: `foreach ($data as $name => $employee)`. Feltétel: nem átfedő, 9–17 közötti feladatok.

### PHP (e: teljes óraszám)

```php
$total = 0;
foreach ($data as $employee) {
    $total += array_sum($employee['tasks']); // értékek = munkaórák
}
```

### HTML (a–e)

```php
<table>
  <thead>
    <tr>
      <th>Név</th>
      <?php for ($hour = 9; $hour < 17; $hour++): ?>
        <th><?= $hour ?>:00</th>
      <?php endfor; ?>
    </tr>
  </thead>
  <tbody>
    <?php foreach ($data as $employee): ?>
      <?php $tasks = $employee['tasks']; $color = $employee['color']; ?>
      <tr>
        <th scope="row"><?= e($employee['name']) ?></th>
        <?php
        $i = 9;
        while ($i < 17):
          if (isset($tasks[$i]) && (int)$tasks[$i] > 0):
            $duration = min((int)$tasks[$i], 17 - $i);
        ?>
            <td colspan="<?= $duration ?>" style="background-color: <?= e($color) ?>;"></td>
            <?php $i += $duration; ?>
          <?php else: ?>
            <td></td>
            <?php $i++; ?>
          <?php endif; ?>
        <?php endwhile; ?>
      </tr>
    <?php endforeach; ?>
  </tbody>
</table>
<p>Összes munkaóra: <?= e($total) ?></p>
```

a) fejléc 1p; b) sorok 1p; c) colspan 3p; d) szín 1p; e) array_sum 2p. Átfedő/határon túli adatnál tisztázni kell az összeg definícióját.

**Teszt:** `11=>3`: 2 üres, colspan=3, 3 üres; szélesség 8 (+név). `[9=>8]`: colspan=8. Üres tasks: 8 üres. Összeg 5+3=8.

## B4 – Weather / Fehér karácsony, napi statisztika (EG4, 8 pont)

Séma: `$weather['2021-12-20'] = [['temp'=>-3,'description'=>'light snow'], ...]`. A `temp` és a dátumkulcs feltételezett, ellenőrizd! 24 rekord/nap (üres/kevesebb is kezelve).

### Adatszerkezet igazítása (csak ha eltér)

Cél: `$daily['2021-12-20']` napi rekordlista. Ha a kulcs `20`, használj `$records = $weather[$day] ?? [];`. Datetime kulcsnál (`2021-12-20 09:00`):

```php
$daily = [];
foreach ($weather as $datetime => $record) {
    $daily[substr($datetime, 0, 10)][] = $record;
}
```

Ha flat lista, és a rekordban `date` string (YYYY-MM-DD vagy YYYY-MM-DD HH:MM):

```php
$daily = [];
foreach ($weather as $record) {
    $daily[substr($record['date'], 0, 10)][] = $record;
}
```

Más dátumformátumnál igazítsd a substr-t. Óra -> rekord belső tömbnél array_column működik.

### PHP (a–f előkészítés)

```php
// Ha a weather már dátum -> rekordlista, ez a sor kell; máskülönben a fenti átalakítás.
$daily = $weather;

function lastWord(string $s): string {
    $words = preg_split('/\s+/u', trim($s), -1, PREG_SPLIT_NO_EMPTY);
    return $words ? (string)end($words) : '';
}

$stats = [];
for ($day = 20; $day <= 26; $day++) {
    $date = sprintf('2021-12-%02d', $day);
    $records = $daily[$date] ?? [];
    // b) napi hőmérsékletek – temp kulcsot a skeleton szerint!
    $temps = array_map('floatval', array_column($records, 'temp'));
    $min = $temps ? min($temps) : null;
    $max = $temps ? max($temps) : null;
    $avg = $temps ? array_sum($temps) / count($temps) : null;
    // A feladat 24 bejegyzést feltételez: array_sum($temps) / 24 is elfogadható, ha biztosan 24.

    // c) módusz: description utolsó szava, amelyik a legtöbbször fordul elő
    $descs = array_column($records, 'description');
    $words = array_map('lastWord', $descs);
    $words = array_filter($words, fn($w) => $w !== '');
    $counts = array_count_values($words);
    arsort($counts);
    $mode = array_key_first($counts); // null, ha nincs adat

    // d) snow-ra végződő description-ök száma
    $snowHours = count(array_filter($descs, fn($d) => str_ends_with(trim($d), 'snow')));

    // e) legalább 8 óra havazás ÉS szigorúan negatív átlag
    $white = $snowHours >= 8 && $avg !== null && $avg < 0;
    $stats[$day] = compact('min', 'max', 'avg', 'mode', 'snowHours', 'white');
}

// f) csak december 25. számít a script betöltésénél
$showSnow = $stats[25]['white'] ?? false;
```

### HTML táblázat (a–e) és script (f)

```php
<table>
  <thead>
    <tr><th>Nap</th><th>Min.</th><th>Max.</th><th>Átlag</th><th>Időjárás</th><th>Havazás (óra)</th></tr>
  </thead>
  <tbody>
    <?php foreach ($stats as $day => $s): ?>
      <tr class="<?= $s['white'] ? 'white' : '' ?>">
        <th scope="row">2021. december <?= $day ?>.</th>
        <td><?= e($s['min'] ?? '–') ?></td>
        <td><?= e($s['max'] ?? '–') ?></td>
        <td><?= $s['avg'] !== null ? e(round($s['avg'], 2)) : '–' ?></td>
        <td><?= e($s['mode'] ?? '–') ?></td>
        <td><?= e($s['snowHours']) ?></td>
      </tr>
    <?php endforeach; ?>
  </tbody>
</table>

<?php if ($showSnow): ?>
  <script src="snow.js"></script>
<?php endif; ?>
```

a) napok 1p; b) min/max/avg 2p; c) utolsó szó módusz 2p; d) snow count 1p; e) white 1p; f) script 1p. White feltételhez nyers átlag, csak kiíráskor kerekíts!

**Teszt:** 8 snow, -0.1 → white; 7 snow, -5 vagy 8 snow, 0 → nem. Script csak dec. 25. fehérnél. Light/heavy snow együtt számít.



