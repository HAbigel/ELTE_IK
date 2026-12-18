<?php
require_once "data.php";

// Segédfüggvény: HTML szöveg és attribútum biztonságos kiírása.
function e($value): string {
    return htmlspecialchars((string)$value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}

// 2.e (3 pont) Az aktuális óra kinyerése a megadott segédfüggvénnyel.
$currentHour = get_datetime_hour($current_datetime);
?>
<!doctype html>
<html lang="hu">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>
      2. feladat - Filmek és vetítések / Task 2 - Movies and Screenings
    </title>
    <link rel="stylesheet" href="index.css" />
  </head>
  <body>
    <header>
      <!-- 2.a (1 pont) A megadott aktuális dátum és idő kiírása. -->
      <h1 id="now">
        2. feladat / Task 2 - Vetítések / Screenings <?= e($current_datetime) ?>
      </h1>
    </header>

    <section id="movie-list">
      <!-- 2.b (2 pont) Egy .movie elem minden filmhez. -->
      <?php foreach ($movies as $movie): ?>
        <article class="movie">
          <div class="movie-content">
            <!-- 2.c (2 pont) A film poszterének kiírása a poster kulcsból. -->
            <img src="<?= e($movie['poster']) ?>" alt="Film poszter / Movie poster" class="poster" />
            <div class="info">
              <!-- 2.b (2 pont) Az adott film címe. -->
              <h2><?= e($movie['title']) ?></h2>
              <?php
              // 2.e (3 pont) Csak a jelenlegi órával azonos vagy későbbi órájú vetítések.
              // A 14:59-es aktuális időnél is megmarad például a 14:10-es vetítés.
              $remaining = array_filter($movie['screenings'], function ($time) use ($currentHour) {
                  return get_datetime_hour($time) >= $currentHour;
              });
              ?>
              <ul class="screening-list">
                <!-- 2.f (2 pont) Ha nincs több vetítés, pontosan egy tájékoztató elem. -->
                <?php if (empty($remaining)): ?>
                  <li>A mai napon nem esedékes több vetítés. / No more screenings of this movie today.</li>
                <?php else: ?>
                  <!-- 2.d (2 pont) A film megmaradt vetítéseinek listázása. -->
                  <?php foreach ($remaining as $time): ?>
                    <li><?= e($time) ?></li>
                  <?php endforeach; ?>
                <?php endif; ?>
              </ul>
            </div>
          </div>
        </article>
      <?php endforeach; ?>
    </section>
  </body>
</html>
