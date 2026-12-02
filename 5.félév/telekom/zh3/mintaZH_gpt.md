# **Telekommunikációs hálózatok – Minta ZH teljes megoldása**

A megoldást a korábban elküldött `oraiAnyagok3zh.txt` tananyag alapján készítem, az órán használt `ip addr`, `ip route`, Kea DHCP, `iptables`, MASQUERADE és DNAT parancsokkal.&#x20;

oraiAnyagok3zh.txt

oraiAnyagok3zh.txt



Minden parancs végén `# (témakör)` formában jelölöm, hogy melyik témakörhöz tartozik. Ez Linuxban megjegyzésnek számít, így a parancsokkal együtt is bemásolható.

## **0. A hálózat elindítása**

Indítsd el a Docker Desktopot, majd Windows PowerShellben, abban a mappában, amelyben a `tests.py` található:

```
python tests.py start # (Kathara – hálózat indítása)
```

Egy másik terminálban:

```
cd lab # (Kathara – munkakönyvtár)
.\connect.bat pc3 # (Kathara – csatlakozás eszközhöz)
```

A továbbiakban mindig annak az eszköznek a termináljába lépj be, amelyet az adott kódblokk előtt megjelölök.

## **A topológia címzése**

| Eszköz | Interfész | IP-cím            |
| ------ | --------- | ----------------- |
| pc1    | eth0      | DHCP              |
| pc2    | eth0      | DHCP              |
| pc3    | eth0      | 172.23.49.100/24  |
| pc4    | eth0      | 172.23.110.100/24 |
| r1     | eth0      | 172.23.49.254/24  |
| r1     | eth1      | 218.112.156.2/24  |
| r2     | eth0      | 172.23.110.254/24 |
| r2     | eth1      | 218.112.156.1/24  |
| r2     | eth2      | 98.208.131.2/24   |
| r3     | eth0      | 64.122.52.1/24    |
| r3     | eth1      | 98.208.131.1/24   |
| r4     | eth0      | 172.23.200.1/24   |
| r4     | eth1      | 64.122.52.2/24    |

## **1. PC3 és PC4 IP-címének beállítása**

**pc3:**

```
ip addr add 172.23.49.100/24 dev eth0 # (IP-címzés)
ip -br addr # (IP-címzés – ellenőrzés)
```

**pc4:**

```
ip addr add 172.23.110.100/24 dev eth0 # (IP-címzés)
ip -br addr # (IP-címzés – ellenőrzés)
```

A `/24` hálózati maszk jelentése `255.255.255.0`.

## **2. A routerek IP-címeinek beállítása**

**r1:**

```
ip addr add 172.23.49.254/24 dev eth0 # (IP-címzés)
ip addr add 218.112.156.2/24 dev eth1 # (IP-címzés)
ip -br addr # (IP-címzés – ellenőrzés)
```

**r2:**

```
ip addr add 172.23.110.254/24 dev eth0 # (IP-címzés)
ip addr add 218.112.156.1/24 dev eth1 # (IP-címzés)
ip addr add 98.208.131.2/24 dev eth2 # (IP-címzés)
ip -br addr # (IP-címzés – ellenőrzés)
```

**r3:**

```
ip addr add 64.122.52.1/24 dev eth0 # (IP-címzés)
ip addr add 98.208.131.1/24 dev eth1 # (IP-címzés)
ip -br addr # (IP-címzés – ellenőrzés)
```

**r4:**

```
ip addr add 172.23.200.1/24 dev eth0 # (IP-címzés)
ip addr add 64.122.52.2/24 dev eth1 # (IP-címzés)
ip -br addr # (IP-címzés – ellenőrzés)
```

Ha valamelyik interfész nincs bekapcsolva, az adott eszközön a megfelelő interfésznévvel add ki:

```
ip link set dev eth0 up # (Interfész aktiválása)
```

## **3. DHCP-szerver konfigurálása**

A tananyagban is használt **Kea DHCP-szervert** kell beállítani.

### **3.1. DHCP konfigurációs fájl**

**r4:**

```
mv /etc/kea/kea-dhcp4.conf /etc/kea/kea-dhcp4.conf.old # (DHCP – biztonsági mentés)
nano /etc/kea/kea-dhcp4.conf # (DHCP – konfiguráció)
```

A fájl teljes tartalma legyen:

```
{
  "Dhcp4": {
    "interfaces-config": {
      "interfaces": ["eth0"]
    },
    "valid-lifetime": 1800,
    "max-valid-lifetime": 3600,
    "subnet4": [
      {
        "subnet": "172.23.200.0/24",
        "pools": [
          {
            "pool": "172.23.200.101 - 172.23.200.102"
          }
        ],
        "option-data": [
          {
            "name": "routers",
            "data": "172.23.200.1"
          },
          {
            "name": "subnet-mask",
            "data": "255.255.255.0"
          }
        ]
      }
    ]
  }
}
```

| Beállítás            | Jelentés               |
| -------------------- | ---------------------- |
| `interfaces`         | Kiszolgált interfészek |
| `valid-lifetime`     | Bérleti idő            |
| `max-valid-lifetime` | Maximális bérleti idő  |
| `subnet`             | Kiszolgált alhálózat   |
| `pool`               | Kiosztható IP-címek    |
| `routers`            | Alapértelmezett átjáró |
| `subnet-mask`        | Hálózati maszk         |

Mentés nanóban: `Ctrl+O`, `Enter`, majd kilépés `Ctrl+X`.

### **3.2. DHCP-szerver elindítása**

**r4:**

```
systemctl start kea-dhcp4-server # (DHCP – szerver indítása)
systemctl status kea-dhcp4-server # (DHCP – ellenőrzés)
```

Ha már korábban elindítottad a szervert, de módosítottad a konfigurációt:

```
systemctl restart kea-dhcp4-server # (DHCP – újraindítás)
```

### **3.3. IP-cím kérése a klienseken**

**pc1:**

```
dhclient -v # (DHCP – IP-cím kérése)
ip -br addr # (DHCP – kapott IP-cím ellenőrzése)
ip route # (DHCP – kapott átjáró ellenőrzése)
cat /var/lib/dhcp/dhclient.leases # (DHCP – bérleti adatok)
```

**pc2:**

```
dhclient -v # (DHCP – IP-cím kérése)
ip -br addr # (DHCP – kapott IP-cím ellenőrzése)
ip route # (DHCP – kapott átjáró ellenőrzése)
cat /var/lib/dhcp/dhclient.leases # (DHCP – bérleti adatok)
```

Várható eredmény:

| Beállítás | pc1            | pc2            |
| --------- | -------------- | -------------- |
| IP-cím    | 172.23.200.101 | 172.23.200.102 |
| Prefix    | /24            | /24            |
| Átjáró    | 172.23.200.1   | 172.23.200.1   |

A két kiosztott IP-cím sorrendje felcserélődhet, ez nem probléma.

Ha új IP-címet kell kérni, mindkét PC-n:

```
dhclient -r # (DHCP – IP-cím visszaadása)
dhclient -v # (DHCP – új IP-cím kérése)
```

## **4. Alapértelmezett útvonalak beállítása**

**pc3:**

```
ip route add default dev eth0 via 172.23.49.254 # (Routing – default route)
ip route # (Routing – ellenőrzés)
```

**pc4:**

```
ip route add default dev eth0 via 172.23.110.254 # (Routing – default route)
ip route # (Routing – ellenőrzés)
```

A pc1-en és a pc2-n ezt nem kell manuálisan beállítani, mert a DHCP automatikusan megadja.

## **5. Statikus routing beállítása az összes routeren**

Ez a feladatsor egyik legfontosabb része. Az órán tanult szintaxist használjuk:&#x20;

oraiAnyagok3zh.txt



```
ip route add <célhálózat> dev <kimenő interfész> via <következő router IP-címe>
```

**Mindig a szomszédos router IP-címét kell megadni átjáróként**, nem a célhálózat routerének címét.

Egyszerűsített topológia a routing-bejegyzések meghatározásához.

### **5.1. r1 konfigurálása**

Közvetlenül csatlakozik:

- 172.23.49.0/24
- 218.112.156.0/24

Minden más hálózatot az r2-n keresztül ér el.

**r1:**

```
ip route add 172.23.200.0/24 dev eth1 via 218.112.156.1 # (Statikus routing)
ip route add 172.23.110.0/24 dev eth1 via 218.112.156.1 # (Statikus routing)
ip route add 64.122.52.0/24 dev eth1 via 218.112.156.1 # (Statikus routing)
ip route add 98.208.131.0/24 dev eth1 via 218.112.156.1 # (Statikus routing)
ip route # (Routing – ellenőrzés)
```

### **5.2. r2 konfigurálása**

Közvetlenül csatlakozik a 172.23.110.0/24, 218.112.156.0/24 és 98.208.131.0/24 hálózatokhoz.

**r2:**

```
ip route add 172.23.200.0/24 dev eth2 via 98.208.131.1 # (Statikus routing)
ip route add 64.122.52.0/24 dev eth2 via 98.208.131.1 # (Statikus routing)
ip route add 172.23.49.0/24 dev eth1 via 218.112.156.2 # (Statikus routing)
ip route # (Routing – ellenőrzés)
```

### **5.3. r3 konfigurálása**

Közvetlenül csatlakozik a 64.122.52.0/24 és 98.208.131.0/24 hálózatokhoz.

**r3:**

```
ip route add 172.23.200.0/24 dev eth0 via 64.122.52.2 # (Statikus routing)
ip route add 172.23.110.0/24 dev eth1 via 98.208.131.2 # (Statikus routing)
ip route add 172.23.49.0/24 dev eth1 via 98.208.131.2 # (Statikus routing)
ip route add 218.112.156.0/24 dev eth1 via 98.208.131.2 # (Statikus routing)
ip route # (Routing – ellenőrzés)
```

### **5.4. r4 konfigurálása**

Közvetlenül csatlakozik a 172.23.200.0/24 és 64.122.52.0/24 hálózatokhoz.

**r4:**

```
ip route add 172.23.110.0/24 dev eth1 via 64.122.52.1 # (Statikus routing)
ip route add 172.23.49.0/24 dev eth1 via 64.122.52.1 # (Statikus routing)
ip route add 98.208.131.0/24 dev eth1 via 64.122.52.1 # (Statikus routing)
ip route add 218.112.156.0/24 dev eth1 via 64.122.52.1 # (Statikus routing)
ip route # (Routing – ellenőrzés)
```

### **5.5. Routing összefoglaló táblázat**

A `közvetlen` hálózatokhoz nem kell külön bejegyzés, mert az IP-cím beállításakor automatikusan létrejönnek.

| Célhálózat       | r1        | r2        | r3        | r4        |
| ---------------- | --------- | --------- | --------- | --------- |
| 172.23.200.0/24  | r2        | r3        | r4        | Közvetlen |
| 172.23.110.0/24  | r2        | Közvetlen | r2        | r3        |
| 172.23.49.0/24   | Közvetlen | r1        | r2        | r3        |
| 64.122.52.0/24   | r2        | r3        | Közvetlen | Közvetlen |
| 98.208.131.0/24  | r2        | Közvetlen | Közvetlen | r3        |
| 218.112.156.0/24 | Közvetlen | Közvetlen | r2        | r3        |

Összesen **15 manuális statikus routing-bejegyzés** szükséges.

### **5.6. A hálózat tesztelése**

**pc1:**

```
ping -c 3 172.23.200.1 # (ICMP – saját router ellenőrzése)
ping -c 3 172.23.110.100 # (ICMP – pc4 elérése)
ping -c 3 172.23.49.100 # (ICMP – pc3 elérése)
```

**pc3:**

```
ping -c 3 172.23.200.101 # (ICMP – pc1 vagy pc2 elérése)
ping -c 3 172.23.200.102 # (ICMP – pc1 vagy pc2 elérése)
ping -c 3 172.23.110.100 # (ICMP – pc4 elérése)
```

Ezen a ponton minden fenti pingnek működnie kell.

Ha nem működik a routing, kiegészítő ellenőrzésként mindegyik routeren:

```
sysctl net.ipv4.ip_forward # (IP forwarding – ellenőrzés)
```

Ha az érték 0, akkor:

```
sysctl -w net.ipv4.ip_forward=1 # (IP forwarding – engedélyezés)
```

Ez valószínűleg eleve engedélyezett a Kathara routereken.

## **6. ICMP echo-reply csomagok tiltása**

Ez a **tűzfal / iptables** témakörhöz tartozik.

A feladat három külön szabályt kér, mert három IP-címet használunk a 172.23.200.0/24-es hálózatban:

- 172.23.200.1 – r4
- 172.23.200.101 – DHCP-kliens
- 172.23.200.102 – DHCP-kliens

**r2:**

```
iptables -I FORWARD -t filter -p icmp --icmp-type echo-reply -s 172.23.200.1 -j DROP # (Tűzfal – ICMP tiltása)
iptables -I FORWARD -t filter -p icmp --icmp-type echo-reply -s 172.23.200.101 -j DROP # (Tűzfal – ICMP tiltása)
iptables -I FORWARD -t filter -p icmp --icmp-type echo-reply -s 172.23.200.102 -j DROP # (Tűzfal – ICMP tiltása)
iptables -L FORWARD -n -v --line-numbers # (Tűzfal – ellenőrzés)
```

### **A parancs értelmezése**

| Paraméter                | Jelentés                         |
| ------------------------ | -------------------------------- |
| `-I`                     | Szabály beszúrása a lánc elejére |
| `FORWARD`                | Routeren áthaladó csomagok       |
| `-t filter`              | Csomagszűrési tábla              |
| `-p icmp`                | ICMP protokoll                   |
| `--icmp-type echo-reply` | Ping válaszcsomag                |
| `-s`                     | Forrás IP-címe                   |
| `-j DROP`                | Csomag eldobása                  |

### **Miért csak az egyik irányban tiltja a pinget?**

A tiltás kizárólag a bal oldali hálózatból származó válaszcsomagokra vonatkozik. A köztes routereket az ábra egyszerűsítve mutatja.

### **Tesztelés**

**pc1:**

```
ping -c 3 172.23.49.100 # (Tűzfal tesztelése – működnie kell)
```

**pc3:**

```
ping -c 3 172.23.200.1 # (Tűzfal tesztelése – sikertelen)
ping -c 3 172.23.200.101 # (Tűzfal tesztelése – sikertelen)
ping -c 3 172.23.200.102 # (Tűzfal tesztelése – sikertelen)
```

**Fontos:** ezt nem szabad egyetlen `-s 172.23.200.0/24` szabállyal megoldani, még ha működne is, mert a feladat három külön szabályt kér.

## **7. NAT beállítása az r4 routeren**

A 172.23.200.0/24 hálózat eszközeit az r4 külső IP-címe mögé rejtjük.

**r4:**

```
iptables -A POSTROUTING -t nat -s 172.23.200.0/24 -o eth1 -j MASQUERADE # (NAT – MASQUERADE)
iptables -t nat -L -n -v # (NAT – ellenőrzés)
```

A két kliens kifelé az r4 eth1 interfészének IP-címével jelenik meg.

### **A parancs értelmezése**

| Paraméter            | Jelentés                                    |
| -------------------- | ------------------------------------------- |
| `-A POSTROUTING`     | Szabály hozzáadása a kilépés előtti lánchoz |
| `-t nat`             | NAT tábla                                   |
| `-s 172.23.200.0/24` | Forráshálózat                               |
| `-o eth1`            | Kimenő interfész                            |
| `-j MASQUERADE`      | Forrás IP-cím átírása                       |

### **Tesztelés**

**pc3:**

```
tcpdump -lvvn -i eth0 icmp # (NAT – csomagok megfigyelése)
```

Közben egy másik terminálban, **pc1-en:**

```
ping -c 3 172.23.49.100 # (NAT – tesztelés)
```

A pc3-on látható forrás IP-címnek `64.122.52.2`-nek kell lennie, nem a pc1 eredeti IP-címének.

## **8. NAT beállítása az r2 routeren**

A 172.23.110.0/24 hálózatot kell NAT-olni az eth1 interfészen.

**r2:**

```
iptables -A POSTROUTING -t nat -s 172.23.110.0/24 -o eth1 -j MASQUERADE # (NAT – MASQUERADE)
iptables -t nat -L -n -v # (NAT – ellenőrzés)
```

Ebben az esetben:

| Beállítás             | Érték          |
| --------------------- | -------------- |
| Eredeti forrás IP-cím | 172.23.110.100 |
| Kimenő interfész      | eth1           |
| Új forrás IP-cím      | 218.112.156.1  |

### **Tesztelés**

**pc3:**

```
tcpdump -lvvn -i eth0 icmp # (NAT – csomagok megfigyelése)
```

Közben **pc4-en:**

```
ping -c 3 172.23.49.100 # (NAT – tesztelés)
```

A pc3-ra érkező csomagok forrás IP-címe `218.112.156.1` lesz.

## **9. Port forwarding beállítása**

A feladatban a pc3 már futtat webszervert, ezért nem kell külön Apache-szervert indítani.

Az r1 publikus oldalára érkező, 80-as portot célzó TCP-csomagokat át kell irányítani a pc3-ra.

**r1:**

```
iptables -A PREROUTING -t nat -i eth1 -d 218.112.156.2 -p tcp --dport 80 -j DNAT --to-destination 172.23.49.100:80 # (Port forwarding – DNAT)
iptables -t nat -L -n -v # (Port forwarding – ellenőrzés)
```

### **A parancs értelmezése**

| Paraméter          | Jelentés              |
| ------------------ | --------------------- |
| `-A PREROUTING`    | Routing előtti lánc   |
| `-t nat`           | NAT tábla             |
| `-i eth1`          | Bejövő interfész      |
| `-d 218.112.156.2` | Eredeti cél IP-cím    |
| `-p tcp`           | TCP protokoll         |
| `--dport 80`       | Eredeti célport       |
| `-j DNAT`          | Célcím átírása        |
| `--to-destination` | Új cél IP-cím és port |

### **Tesztelés**

**pc1:**

```
links 218.112.156.2 # (Port forwarding – HTTP teszt)
```

**pc2:**

```
links 218.112.156.2 # (Port forwarding – HTTP teszt)
```

**pc4:**

```
links 218.112.156.2 # (Port forwarding – HTTP teszt)
```

A várt eredmény:

[http://218.112.156.2](http://218.112.156.2?utm_source=chatgpt.com)

This is a sample public website

A DNAT-nál az órai példához hasonlóan a külső interfészt adtuk meg. Ez a más eszközökről érkező külső HTTP-kéréseket kezeli; magán az r1-en helyben generált kérés nem halad át a PREROUTING láncon.

## **10. A teljes megoldás ellenőrzése**

A saját számítógépeden, a `tests.py`-t tartalmazó mappában futtasd:

```
python tests.py check ZF49zydLb93S # (ZH – automatikus ellenőrzés)
```

Érdemes minden feladat után külön is lefuttatni, így hamarabb kiderül, ha valamelyik beállítást elrontottad.

### **ZH ellenőrzőlista**

0/11

pc3 és pc4 IP-címe (2 cím)

Routerek IP-címei (9 cím)

DHCP-szerver és mindkét kliens

pc3 és pc4 default route (2 bejegyzés)

Statikus routing (15 bejegyzés)

ICMP tiltása r2-n (3 szabály)

NAT r4-en (1 szabály)

NAT r2-n (1 szabály)

Port forwarding r1-en (1 szabály)

Végső tests.py check

lab/shared mappa tömörítése

## **11. Hasznos hibakeresési parancsok**

Ezek nem kötelező részei a megoldásnak, de nagyon hasznosak, ha a ZH-n hibázol.

### **IP-címzés**

```
ip -br addr # (IP-címzés – címek listázása)
ip -br link # (Interfészek – állapot ellenőrzése)
ip addr del 172.23.49.100/24 dev eth0 # (IP-címzés – példa cím törlésére)
```

### **Routing**

```
ip route # (Routing – routing tábla listázása)
ip route get 172.23.49.100 # (Routing – kiválasztott útvonal ellenőrzése)
ip route del 172.23.49.0/24 dev eth1 via 64.122.52.1 # (Routing – példa bejegyzés törlésére r4-en)
```

### **DHCP**

```
systemctl status kea-dhcp4-server # (DHCP – szerver állapota)
systemctl restart kea-dhcp4-server # (DHCP – szerver újraindítása)
dhclient -r # (DHCP – cím visszaadása)
dhclient -v # (DHCP – új cím kérése)
```

### **Tűzfal**

```
iptables -L FORWARD -n -v --line-numbers # (Tűzfal – szabályok listázása)
iptables -D FORWARD 1 # (Tűzfal – első szabály törlése)
iptables -S # (Tűzfal – szabályok parancsformátumban)
```

### **NAT**

```
iptables -t nat -L -n -v --line-numbers # (NAT – szabályok listázása)
iptables -t nat -S # (NAT – szabályok parancsformátumban)
iptables -t nat -D POSTROUTING 1 # (NAT – első POSTROUTING szabály törlése)
iptables -t nat -D PREROUTING 1 # (DNAT – első PREROUTING szabály törlése)
```

A törlőparancsokat csak akkor add ki, ha valóban hibás az adott beállítás.

### **STP – Spanning Tree Protocol**

A topológiában a három switch között hurok található. A feladat nem kér külön STP-konfigurációt, ezért normál esetben nem kell a switchekhez hozzányúlni.

Ha viszont a DHCP vagy a bal oldali hálózat kommunikációja nem működik, ellenőrizheted a sw1, sw2 és sw3 eszközökön:

```
brctl show # (STP – bridge ellenőrzése)
brctl showstp br0 # (STP – portok állapota)
```

Ha a bridge neve `br0`, és az STP nincs engedélyezve:

```
ip link set br0 type bridge stp_state 1 # (STP – engedélyezés)
```

## **12. A ZH-hoz szükséges parancsok rövid összefoglalója**

Ezeket a parancsmintákat érdemes megtanulnod, mert egy másik topológia esetén is ugyanígy működnek, csak a paramétereket kell megváltoztatni.

| Témakör              | Parancsminta                                                                                   |
| -------------------- | ---------------------------------------------------------------------------------------------- |
| IP-címzés            | `ip addr add IP/24 dev ethX`                                                                   |
| Interfész            | `ip link set dev ethX up`                                                                      |
| Default route        | `ip route add default dev ethX via IP`                                                         |
| Statikus routing     | `ip route add HÁLÓZAT/24 dev ethX via IP`                                                      |
| DHCP konfiguráció    | `nano /etc/kea/kea-dhcp4.conf`                                                                 |
| DHCP indítása        | `systemctl start kea-dhcp4-server`                                                             |
| DHCP újraindítása    | `systemctl restart kea-dhcp4-server`                                                           |
| DHCP-kliens          | `dhclient -v`                                                                                  |
| DHCP cím visszaadása | `dhclient -r`                                                                                  |
| Tűzfal               | `iptables -I FORWARD -t filter -p icmp --icmp-type echo-reply -s IP -j DROP`                   |
| NAT                  | `iptables -A POSTROUTING -t nat -s HÁLÓZAT/24 -o ethX -j MASQUERADE`                           |
| Port forwarding      | `iptables -A PREROUTING -t nat -i ethX -d IP -p tcp --dport 80 -j DNAT --to-destination IP:80` |
| ICMP                 | `ping -c 3 IP`                                                                                 |
| HTTP                 | `links IP`                                                                                     |
| Csomagfigyelés       | `tcpdump -lvvn -i ethX`                                                                        |

## **13. Melyik tananyagrészeket kell megtanulnod ehhez a ZH-hoz?**

A korábban elküldött tananyag alapján a feladat elsősorban a **9. és 10. gyakorlatra** épül.

| Témakör                | Fontosság ehhez a mintához |
| ---------------------- | -------------------------- |
| IPv4-címzés            | Kiemelten fontos           |
| Statikus routing       | Kiemelten fontos           |
| DHCP / Kea             | Kiemelten fontos           |
| Tűzfal / iptables      | Kiemelten fontos           |
| NAT / MASQUERADE       | Kiemelten fontos           |
| Port forwarding / DNAT | Kiemelten fontos           |
| Ping, tcpdump          | Fontos                     |
| STP                    | Kiegészítő                 |
| ARP                    | Kiegészítő                 |
| SSH                    | Nem szerepel               |
| OSPF                   | Nem szerepel               |
| DNS / BIND9            | Nem szerepel               |

**A legfontosabb három megjegyzendő iptables-lánc:**

**FORWARD**

Áthaladó csomag szűrése

Tűzfal

**POSTROUTING**

Forrás IP-cím átírása

MASQUERADE

**PREROUTING**

Cél IP-cím átírása

DNAT

A megoldás a megadott topológia és az órai tananyag alapján készült. A konkrét Kathara ZIP-csomagban nem futtattam le a teszteket, így a pontozó eredményét nem tudom garantálni. Az IP forwarding és az STP ellenőrzését kiegészítő hibakeresési lehetőségként adtam hozzá.