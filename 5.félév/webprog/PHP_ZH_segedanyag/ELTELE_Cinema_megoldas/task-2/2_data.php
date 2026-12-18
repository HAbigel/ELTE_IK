<?php
$current_datetime = "06.04. Csütörtök 14:00";

function get_datetime_hour(string $datetime): int
{
  preg_match('/(\d{2}):\d{2}$/', $datetime, $matches);
  return (int)$matches[1];
}

$movies = [
  [
    "id" => "m1",
    "title" => "Revengers: You Don't Follow The Canon Anymore Do You",
    "poster" => "src/revengers.png",
    "screenings" => [
      "09:15", "10:25", "12:35", "14:45", "16:30", "18:00", "19:20", "20:45", "22:15", "23:45", "00:50",
    ],
  ],
  [
    "id" => "m2",
    "title" => "Cowboy and Frog",
    "poster" => "src/cowboy.png",
    "screenings" => [
      "09:40", "10:50", "13:00", "15:15", "16:10", "17:20", "18:40", "20:00", "21:30", "22:40", "00:05",
    ],
  ],
  [
    "id" => "m3",
    "title" => "Pocahontas: Fire and Ash",
    "poster" => "src/pocahontas.png",
    "screenings" => [
      "10:00", "13:40", "15:50", "17:40", "19:45", "21:50", "23:20",
    ],
  ],
  [
    "id" => "m4",
    "title" => "Fast Cars, Family, Somehow Space",
    "poster" => "src/fast.png",
    "screenings" => [
      "11:20", "14:10", "16:55", "19:00", "21:10", "23:00", "00:30",
    ],
  ],
  [
    "id" => "m5",
    "title" => "Matt Damon is left alone isolated again",
    "poster" => "src/damon.png",
    "screenings" => [
      "12:00", "18:15", "20:20",
    ],
  ],
];
