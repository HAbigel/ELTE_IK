<?php
// Segédfüggvény: HTML szöveg és attribútum biztonságos kiírása.
function e($value): string {
    return htmlspecialchars((string)$value, ENT_QUOTES | ENT_SUBSTITUTE, 'UTF-8');
}

// A mezők beolvasása. A hiányzó vagy tömbként beküldött mező üresnek számít.
function field(string $key): string {
    $value = $_POST[$key] ?? '';
    return is_string($value) ? $value : '';
}

$submitted = $_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['form-submitted']);
$errors = [];
$name = field('name');
$email = field('email');
$tickets = field('tickets');
$payment = field('payment');

if ($submitted) {
    // 1.a (2 pont) Minden mező kitöltése kötelező.
    foreach (compact('name', 'email', 'tickets', 'payment') as $key => $value) {
        if (trim($value) === '') {
            $errors[$key] = 'A mező kitöltése kötelező! / This field is required!';
        }
    }

    // 1.b (1 pont) A név legalább 3 karakter hosszú.
    // A preg_match_all UTF-8 karaktereket számol, nem bájtokat.
    $nameLength = preg_match_all('/./us', trim($name));
    if (!isset($errors['name']) && ($nameLength === false || $nameLength < 3)) {
        $errors['name'] = 'A név legalább 3 karakter legyen!';
    }

    // 1.c (1 pont) Az e-mail formailag helyes.
    if (!isset($errors['email']) && filter_var(trim($email), FILTER_VALIDATE_EMAIL) === false) {
        $errors['email'] = 'Érvénytelen e-mail cím!';
    }

    // 1.d (1 pont) A jegyszám pozitív egész szám, legfeljebb 10.
    if (!isset($errors['tickets'])) {
        $number = filter_var(trim($tickets), FILTER_VALIDATE_INT);
        if ($number === false) {
            $errors['tickets'] = 'Egész szám szükséges!';
        } elseif ($number <= 0) {
            $errors['tickets'] = 'A jegyszám pozitív legyen!';
        } elseif ($number > 10) {
            $errors['tickets'] = 'Legfeljebb 10 jegy vásárolható!';
        }
    }

    // 1.e (1 pont) A fizetési mód csak cash vagy card lehet.
    if (!isset($errors['payment']) && !in_array($payment, ['cash', 'card'], true)) {
        $errors['payment'] = 'Csak cash vagy card választható!';
    }
}

// 1.f (2 pont) Siker kizárólag beküldött, hibátlan űrlapnál.
$success = $submitted && empty($errors);
?>
<!doctype html>
<html lang="hu">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>1. feladat - Jegyvásárló űrlap / Task 1 - Ticket Purchase Form</title>
    <link rel="stylesheet" href="index.css" />
  </head>
  <body>
    <h1>1. feladat - Jegyvásárló űrlap / Task 1 - Ticket Purchase Form</h1>

    <!-- 1.f (2 pont) Állapottartó űrlap: value, selected, hibaüzenetek. -->
    <form method="post" class="booking-form" novalidate>
      <input type="hidden" name="form-submitted" value="1" />

      <label for="name">Név / Name</label>
      <input id="name" name="name" type="text" value="<?= e($name) ?>" />
      <?php if (isset($errors['name'])): ?>
        <div class="error"><?= e($errors['name']) ?></div>
      <?php endif; ?>

      <label for="email">E-mail</label>
      <input id="email" name="email" type="text" value="<?= e($email) ?>" />
      <?php if (isset($errors['email'])): ?>
        <div class="error"><?= e($errors['email']) ?></div>
      <?php endif; ?>

      <label for="tickets">Jegyek száma / Number of tickets</label>
      <input id="tickets" name="tickets" type="number" min="1" max="10" value="<?= e($tickets) ?>" />
      <?php if (isset($errors['tickets'])): ?>
        <div class="error"><?= e($errors['tickets']) ?></div>
      <?php endif; ?>

      <label for="payment">Fizetési mód / Payment method</label>
      <select id="payment" name="payment">
        <option value="">- Válassz / Choose -</option>
        <option value="cash" <?= $payment === 'cash' ? 'selected' : '' ?>>Cash</option>
        <option value="card" <?= $payment === 'card' ? 'selected' : '' ?>>Card</option>
      </select>
      <?php if (isset($errors['payment'])): ?>
        <div class="error"><?= e($errors['payment']) ?></div>
      <?php endif; ?>

      <button type="submit">Jegyvásárlás / Submit booking</button>
    </form>

    <!-- 1.f (2 pont) A success div csak hibátlan beküldésnél jelenik meg. -->
    <?php if ($success): ?>
      <div id="success">Sikeres jegyvásárlás! / Booking successful!</div>
    <?php endif; ?>

    <!-- Ezeket a tesztgombokat készen kapod. Mindegyik erre az oldalra küld POST kérést. -->
    <!-- These test buttons are provided. Each of them sends a POST request to this page. -->
    <h2>Tesztek / Tests (POST)</h2>
    <ul id="tests">
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="John Elto" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="2" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">Jó adatok / Correct data</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <button type="submit">Minden hiányzik / Everything missing</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="2" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">Hiányzó név / Missing name</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="Jo" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="2" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">Túl rövid név / Name too short</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="John Elto" />
          <input type="hidden" name="email" value="bademail" />
          <input type="hidden" name="tickets" value="2" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">E-mail hibás formátum / Invalid email</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="John Elto" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="abc" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">Jegyek nem szám / Tickets not a number</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="John Elto" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="-3" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">Jegyek negatív / Negative tickets</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="John Elto" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="2.5" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">
            Jegyek nem egész / Tickets not whole number
          </button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="John Elto" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="11" />
          <input type="hidden" name="payment" value="card" />
          <button type="submit">Túl sok jegy / Too many tickets</button>
        </form>
      </li>
      <li>
        <form method="post">
          <input type="hidden" name="form-submitted" value="1" />
          <input type="hidden" name="name" value="John Elto" />
          <input type="hidden" name="email" value="john@elto.hu.com" />
          <input type="hidden" name="tickets" value="2" />
          <input type="hidden" name="payment" value="bitcoin" />
          <button type="submit">
            Ismeretlen fizetési mód / Unknown payment
          </button>
        </form>
      </li>
    </ul>
  </body>
</html>
