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

// 3.b (2 pont) Az összes reklám lekérése a checkboxokhoz.
$commercials = $db->query('SELECT * FROM commercials ORDER BY id');
$title = '';
$durationRaw = '';
$selected = [];
$error = '';

// 3.c (2 pont) Új film felvitele a POST űrlapból.
if ($_SERVER['REQUEST_METHOD'] === 'POST' && ($_POST['action'] ?? '') === 'add-movie') {
    $title = is_string($_POST['title'] ?? null) ? $_POST['title'] : '';
    $durationRaw = is_string($_POST['duration'] ?? null) ? $_POST['duration'] : '';
    $duration = filter_var(trim($durationRaw), FILTER_VALIDATE_INT, [
        'options' => ['min_range' => 1]
    ]);

    // 3.d (3 pont) A kijelölt reklámok azonosítói, JSON-tömbként mentve.
    $selected = selectedIds($_POST['commercials'] ?? [], $commercials);
    $commercialsJson = json_encode($selected);

    if (trim($title) === '' || $duration === false) {
        $error = 'Cím és pozitív egész hossz szükséges!';
    } else {
        // 3.c–d: Paraméterezett INSERT a tartós SQLite-adatbázisba.
        $db->execute(
            'INSERT INTO movies (title, duration, commercials) VALUES (:title, :duration, :commercials)',
            ['title' => trim($title), 'duration' => $duration, 'commercials' => $commercialsJson]
        );
        // POST-Redirect-GET: frissítéskor ne történjen dupla beszúrás.
        header('Location: index.php');
        exit;
    }
}

// 3.a (2 pont) A filmek lekérése a friss adatbázisból.
$movies = $db->query('SELECT * FROM movies ORDER BY id');
?>
<!doctype html>
<html lang="hu">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>3. feladat - Film admin / Task 3 - Movie Admin</title>
    <link rel="stylesheet" href="index.css" />
  </head>
  <body>
    <h1>3. feladat - Film admin / Task 3 - Movie Admin</h1>

    <!-- Ezt a gombot készen kapod. Visszaállítja az adatbázis kiinduló tartalmát, és törli a munkamenetet. -->
    <!-- This button is provided. It restores the initial content of the database and destroys the session. -->
    <div id="db-tools">
      <a href="setup.php">Adatbázis újraépítése / Rebuild database</a>
    </div>

    <section id="movie-list">
      <h2>Filmek / Movies</h2>

      <!-- 3.a (2 pont) A filmek listázása; 3.e (2 pont) link a részletező oldalra. -->
      <ul>
        <?php foreach ($movies as $movie): ?>
          <li>
            <a href="movie.php?id=<?= (int)$movie['id'] ?>"><?= e($movie['title']) ?> (<?= (int)$movie['duration'] ?> perc / minutes)</a>
          </li>
        <?php endforeach; ?>
      </ul>
    </section>

    <section id="add-movie">
      <h2>Új film / New movie</h2>
      <?php if ($error !== ''): ?>
        <div class="error"><?= e($error) ?></div>
      <?php endif; ?>
      <!-- 3.c (2 pont) Az új film címe és hossza a POST űrlapban. -->
      <form method="post">
        <input type="hidden" name="action" value="add-movie" />

        <label for="title">Film cím / Movie title</label>
        <input id="title" name="title" type="text" required value="<?= e($title) ?>" />

        <label for="duration">Hossz (perc) / Duration (minutes)</label>
        <input id="duration" name="duration" type="number" min="1" required value="<?= e($durationRaw) ?>" />

        <fieldset>
          <legend>Reklámok / Commercials</legend>
          <!-- 3.b (2 pont) Reklámonként checkbox, value = az adott reklám ID-ja. -->
          <?php foreach ($commercials as $commercial): ?>
            <label>
              <input type="checkbox" name="commercials[]" value="<?= (int)$commercial['id'] ?>"
                <?= in_array((int)$commercial['id'], $selected, true) ? 'checked' : '' ?> />
              <?= (int)$commercial['id'] ?> - <?= e($commercial['title']) ?>
            </label>
          <?php endforeach; ?>
        </fieldset>

        <button type="submit">Film mentése / Save movie</button>
      </form>
    </section>
  </body>
</html>
