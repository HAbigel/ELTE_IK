Aukció
Egy aukciós ház reprezentációját fogjuk elkészíteni. Az aukciós ház modern művészeket foglalkoztat, akik Non-fungible token (Linkek egy külső oldalra), röviden NFT technológia segítségével értékesítik a műveiket. Mi ezeket az NFT-ket fogjuk kezelni, maguk a műtárgyak nem jelennek meg a programban.

A szövegben a nagybetűvel szedett értékek konstansok, a kiinduló AuctionHouse.java fájlban találhatók meg. Ugyanebben a fájlban van a runChecks() metódus, amire a főprogram az utolsó lépésében áthív, ez a tesztelő kód -- nem garantálja a program működésének helyességét, de ha azt írja, hogy valami rossz, akkor minden bizonnyal még nem helyes a program.

A fájl végén található sleepForMsec segédfüggvényt lehet használni várakozáshoz, a getRandomBetween segédfüggvényt pedig véletlenszámok generálására.

1. Feladat: művész (max. 10 pont)
Ebben a feladatban is és minden további részben is úgy kell megírni a kódot, hogy ne fordulhasson benne elő se versenyhelyzet, se holtpont.

A megoldás részletei TODO alakban olvashatók a fent letölthető, kiinduló AuctionHouse.java fájlban.

A főprogram elindítja a művészeket (és majd a további feladatokban a többi szereplőt is) egy-egy szálként és bevárja, hogy mindenki elkészüljön. A helyesen működő programban minden szereplő önmagától le kell, hogy álljon pár másodpercen belül.

A programban ARTIST_COUNT művészt foglalkoztatunk, akik 20 ezredmásodpercenként létrehoznak egy-egy műalkotást véletlenszerűen 100..1000 közötti áron, és beteszik az nfts tömb soron következő elemébe. Ha már több műalkotás nem fér be a nfts tömbbe, vagy ha a remainingNftPrice értéknél ezzel már több lenne a műalkotások összértéke, akkor a művész befejezi az alkotást.

2. Feladat: árverésvezető (max. 15 pont)
Az árverésvezető addig dolgozik, amíg a művészek közül még van aktív, illetve azután, hogy minden művész elkészült, még 100 árverést folytat le.

Másik szál működését az isAlive() művelet (Linkek egy külső oldalra) meghívásával lehet lekérdezni.
Mindegyik árverés úgy kezdődik, hogy az árverésvezető kiválaszt egy elérhető NFT-t, és az auctionQueue változón keresztül elérhetővé tesz egy BlockingQueue-t, amibe AuctionOffer elemeket küldenek majd be a 3. feladat gyűjtői.

Ebben a feladatban még senki sem fog licitálni, de nem baj, felkészülünk erre az eshetőségre.
Az árverésvezető legfeljebb MAX_AUCTION_OFFERS alkalommal vár licitet az auctionQueuen keresztül, minden alkalommal legfeljebb egy ezredmásodpercig vár arra, hogy megjelenjen egy új licit. Ha a licit jobb árat ajánl, mint a korábbiak, akkor azt tekinti a nyerőnek.
Vigyázat, a futás elején előfordulhat, hogy még nem készült el egy NFT sem, akkor persze még nem lehet árverést indítani.
Ha nem jön új licit az időkorláton belül, vagy MAX_AUCTION_OFFERS licitkör már lezajlott, akkor az árverésvezető lezárja a licitet.
Eltárolja a licit győztesének a nevét. Mást nem kell számon tartani róluk, csak azt, hogy kik győztek (legalább egyszer) árverésen.
A soldItemCount értéke nőjön eggyel.
Két árverés között legyen 3 ezredmásodperc "szünet", ez alatt az auctionQueue legyen null.
3. Feladat: gyűjtő (max. 10 pont)
Legyen COLLECTOR_COUNT darab gyűjtő Collector1, Collector2 stb. néven, akik addig licitálnak a következők szerint, amíg az árverésvezető dolgozik (működik a szála).

A gyűjtő minden licitálási kísérlet előtt véletlenszerűen vár COLLECTOR_MIN_SLEEP..COLLECTOR_MAX_SLEEP másodpercig.

Ezután megnézi, hogy van-e elérhető árverés (az auctionQueue tartalmaz-e érvényes objektumot), ha nem, megnöveli a noAuctionAvailableCount változó értékét, és újra vár.

Ha elérhető aukció, tesz egy 1..MAX_COLLECTOR_OFFER közötti értékű ajánlatot, kivéve, ha ez egy olyan aukció, amin már részt vett.