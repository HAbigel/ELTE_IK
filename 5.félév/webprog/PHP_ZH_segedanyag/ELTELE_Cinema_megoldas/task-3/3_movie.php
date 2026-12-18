<?php
require_once "db.class.php";

use Webprogramming\Db;

// Ajánlott: az előadáson megismert Db osztály. (Ha nyers PDO-val dolgoznál, kommenteld ki az alábbi sort.)
// Recommended: the Db class from the lecture. (If you would rather work with raw PDO, comment out the line below.)
$db = new Db("sqlite:./cinema.db");

// Segédfüggvény: HTML szöveg és attribútum biztonságos kiírása.
function e($value): string {
    return htmlspecialchars((string)$value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}

// Segédfüggvény: a checkboxokból csak létező reklám-ID-k, egész számként.
// A nem kijelölt checkboxok listája üres tömb; ismétlődő ID-kat kiszűrjük.
function selectedIds($raw, array $commercials): array {
    $allowed = array_map('intval', array_column($commercials, 'id'));
    $ids = [];
    foreach (is_array($raw) ? $raw : [] as $value) {
        if (!is_string($value) && !is_int($value)) {
            continue;
        }
        $id = filter_var($value, FILTER_VALIDATE_INT);
        if ($id !== false && in_array($id, $allowed, true)) {
            $ids[] = $id;
        }
    }
    return array_values(array_unique($ids));
}

// 3.e (2 pont) A kiválasztott film betöltése a GET id alapján.
$id = filter_var($_GET['id'] ?? '', FILTER_VALIDATE_INT, ['options' => ['min_range' => 1]]);
if ($id === false) {
    http_response_code(400);
    exit('Hiányzó vagy hibás film ID.');
}
$movie = $db->query('SELECT * FROM movies WHERE id = :id', ['id' => $id])[0] ?? null;
if ($movie === null) {
    http_response_code(404);
    exit('A film nem található.');
}

// 3.f (2 pont) Az összes reklám betöltése a checkboxokhoz.
$commercials = $db->query('SELECT * FROM commercials ORDER BY id');

// 3.h (4 pont) A módosított reklámlista teljes felülírása az adott filmnél.
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $ids = selectedIds($_POST['commercials'] ?? [], $commercials);
    $db->execute(
        'UPDATE movies SET commercials = :commercials WHERE id = :id',
        ['commercials' => json_encode($ids), 'id' => $id]
    );
    // A redirect után már a frissen mentett kijelölések jelennek meg.
    header('Location: movie.php?id=' . $id);
    exit;
}

// 3.g (3 pont) A filmhez mentett JSON visszaalakítása egész ID-k tömbjévé.
$savedIds = json_decode($movie['commercials'], true);
$savedIds = is_array($savedIds) ? array_map('intval', $savedIds) : [];
?>
<!doctype html>
<html lang="hu">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>Film részletek / Movie details</title>
    <link rel="stylesheet" href="movie.css" />
  </head>
  <body>
    <h1><a href="index.php">Home</a> / Film részletek - Movie details</h1>

    <!-- 3.e (2 pont) A kiválasztott film címének és hosszának megjelenítése. -->
    <section id="movie-detail">
      <h2><?= e($movie['title']) ?></h2>
      <p>Hossz / Duration: <?= (int)$movie['duration'] ?> perc / minutes</p>
    </section>

    <section id="commercial-editor">
      <h2>Reklámok / Commercials</h2>
      <!-- 3.h (4 pont) Mentés POST-tal, a kiválasztott film id-ja megmarad. -->
      <form method="post" action="movie.php?id=<?= $id ?>">
        <!-- 3.f (2 pont) Reklámonként checkbox. -->
        <?php foreach ($commercials as $commercial): ?>
          <label>
            <!-- 3.g (3 pont) A filmhez már rendelt reklámok checked állapotban. -->
            <input type="checkbox" name="commercials[]" value="<?= (int)$commercial['id'] ?>"
              <?= in_array((int)$commercial['id'], $savedIds, true) ? 'checked' : '' ?> />
            <?= (int)$commercial['id'] ?> - <?= e($commercial['title']) ?>
          </label>
        <?php endforeach; ?>
        <button type="submit">Ment / Save</button>
      </form>
    </section>
  </body>
</html>
