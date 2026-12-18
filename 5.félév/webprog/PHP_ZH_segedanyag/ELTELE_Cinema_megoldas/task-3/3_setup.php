<?php
/*
 * Ezt a fájlt készen kapod, nem kell módosítanod.
 * Újraépíti a cinema.db adatbázist a kiinduló adatokkal, törli a munkamenetet,
 * majd visszairányít a főoldalra.
 *
 * This file is provided, you do not need to modify it.
 * It rebuilds the cinema.db database with the initial data, destroys the
 * session, then redirects back to the main page.
 *
 * A movies tábla commercials oszlopa a filmhez rendelt reklámok azonosítóit
 * JSON tömbként tárolja, például így: [1,2]
 * The commercials column of the movies table stores the ids of the commercials
 * assigned to the movie as a JSON array, for example: [1,2]
 */
session_start();

require_once "db.class.php";

use Webprogramming\Db;

$db = new Db("sqlite:./cinema.db");

$db->execute("DROP TABLE IF EXISTS movies");
$db->execute("DROP TABLE IF EXISTS commercials");

$db->execute("CREATE TABLE movies (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  title TEXT NOT NULL,
  duration INTEGER NOT NULL,
  commercials TEXT NOT NULL
)");
$db->execute("CREATE TABLE commercials (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  title TEXT NOT NULL
)");

$commercials = ["NukaCola", "MrHandy", "Government PSA", "Vault-Tec lottery"];
foreach ($commercials as $title) {
  $db->execute("INSERT INTO commercials (title) VALUES (:title)", [
    "title" => $title,
  ]);
}

$movies = [
  ["Cowboy and Frog", 102, [1, 2]],
  ["Matt Damon is left alone isolated again", 118, [2]],
  ["Pocahontas: Fire and Ash", 131, [1, 3]],
];
foreach ($movies as [$title, $duration, $commercialIds]) {
  $db->execute(
    "INSERT INTO movies (title, duration, commercials) VALUES (:title, :duration, :commercials)",
    [
      "title" => $title,
      "duration" => $duration,
      "commercials" => json_encode($commercialIds),
    ],
  );
}

$_SESSION = [];
session_destroy();

header("Location: index.php");
exit();
