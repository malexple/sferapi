# SferaPi formula atlas

Сформирован: 2026-12-18T04:02:32.983830599Z

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|images/noise.bmp|388854|0|6|332663|19|332567|linear, period|

## images/noise.bmp

![Formula atlas for images/noise.bmp](formula-atlas-images/images_noise.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|contextual|a=1; b=251; seed=66|3|60221|60232|2.09|2.09|—|7.5203|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=251; seed=66|3|60221|60232|yes|
|period|flagged|p=24|25|61110|61143|no|
|period|flagged|p=27|28|61110|61146|no|

|1|65536|65536|linear|contextual|a=1; b=251; seed=110|3|56810|56821|4.26|4.26|—|7.4607|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=251; seed=110|3|56810|56821|yes|
|period|flagged|p=3|4|56982|56994|no|
|period|flagged|p=6|7|56982|56997|no|

|2|131072|65536|period|flagged|p=3|4|51496|51508|20.23|20.23|—|6.9660|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=3|4|51496|51508|yes|
|period|flagged|p=6|7|51496|51511|no|
|period|flagged|p=27|28|51496|51532|no|

|3|196608|65536|linear|arithmetic|a=11; b=28; seed=120|3|48641|48652|17.20|17.20|—|6.9612|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=11; b=28; seed=120|3|48641|48652|yes|
|linear|arithmetic|a=139; b=156; seed=120|3|48641|48652|no|
|period|flagged|p=3|4|48906|48918|no|

|4|262144|65536|linear|arithmetic|a=11; b=28; seed=177|3|57510|57521|7.24|7.24|—|7.6375|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=11; b=28; seed=177|3|57510|57521|yes|
|linear|arithmetic|a=139; b=156; seed=177|3|57510|57521|no|
|period|flagged|p=3|4|57841|57853|no|

|5|327680|61174|linear|flagged|a=1; b=28; seed=173|3|57889|57900|0.95|0.95|—|7.6450|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=1; b=28; seed=173|3|57889|57900|yes|
|period|contextual|p=1|2|58741|58751|no|
|linear|arithmetic|a=0; b=122; seed=173|3|58743|58754|no|

|images/noise.png|325016|0|5|293959|15|293875|linear|

## images/noise.png

![Formula atlas for images/noise.png](formula-atlas-images/images_noise.png.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|arithmetic|a=1; b=0; seed=137|3|58520|58531|8.94|8.94|—|7.5539|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=128; seed=137|3|58520|58531|no|
|linear|arithmetic|a=193; b=192; seed=137|3|58520|58531|no|
|linear|arithmetic|a=1; b=0; seed=137|3|58520|58531|yes|

|1|65536|65536|linear|arithmetic|a=1; b=0; seed=190|3|58877|58888|8.94|8.94|—|7.5696|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=0; seed=190|3|58877|58888|no|
|linear|arithmetic|a=193; b=64; seed=190|3|58877|58888|no|
|linear|arithmetic|a=1; b=0; seed=190|3|58877|58888|yes|

|2|131072|65536|linear|arithmetic|a=1; b=0; seed=200|3|59641|59652|8.67|8.67|—|7.5784|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=128; seed=200|3|59641|59652|no|
|linear|arithmetic|a=193; b=192; seed=200|3|59641|59652|no|
|linear|arithmetic|a=1; b=0; seed=200|3|59641|59652|yes|

|3|196608|65536|linear|arithmetic|a=1; b=0; seed=60|3|60307|60318|7.97|7.97|—|7.6198|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=128; seed=60|3|60307|60318|no|
|linear|arithmetic|a=193; b=192; seed=60|3|60307|60318|no|
|linear|arithmetic|a=1; b=0; seed=60|3|60307|60318|yes|

|4|262144|62872|linear|arithmetic|a=1; b=0; seed=230|3|56530|56541|8.49|8.49|—|7.5844|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=128; seed=230|3|56530|56541|no|
|linear|arithmetic|a=193; b=64; seed=230|3|56530|56541|no|
|linear|arithmetic|a=1; b=0; seed=230|3|56530|56541|yes|

|images/scene.bmp|388854|0|6|273040|8|272955|period, ranks|

## images/scene.bmp

![Formula atlas for images/scene.bmp](formula-atlas-images/images_scene.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|period|arithmetic|p=3|4|51025|51037|3.44|3.44|—|6.7608|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|arithmetic|p=3|4|51025|51037|yes|
|period|arithmetic|p=9|10|51025|51043|no|
|period|arithmetic|p=12|13|51025|51046|no|

|1|65536|65536|ranks|arithmetic|—|0|49206|49214|0.00|23.34|36.513|5.9276|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|49206|49214|yes|
|period|contextual|p=3|4|50333|50345|no|
|period|contextual|p=6|7|50335|50350|no|

|2|131072|65536|ranks|arithmetic|—|0|40440|40448|0.00|31.92|26.939|5.2010|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|40440|40448|yes|
|linear|arithmetic|a=11; b=28; seed=120|3|41125|41136|no|
|linear|arithmetic|a=139; b=156; seed=120|3|41125|41136|no|

|3|196608|65536|ranks|arithmetic|—|0|39343|39351|0.00|37.14|27.276|5.0290|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|39343|39351|yes|
|orbit|arithmetic|q=[15202, 21374, 10549, 16567]; angle=124.717°; axis=[0.736,0.363,0.571]|8|39345|39361|no|
|linear|arithmetic|a=11; b=28; seed=84|3|40365|40376|no|

|4|262144|65536|ranks|arithmetic|—|0|44899|44907|0.00|23.93|28.255|5.5996|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|44899|44907|yes|
|linear|arithmetic|a=11; b=28; seed=111|3|45320|45331|no|
|linear|arithmetic|a=139; b=156; seed=111|3|45320|45331|no|

|5|327680|61174|period|arithmetic|p=3|4|48042|48054|2.34|2.34|—|6.7693|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|arithmetic|p=3|4|48042|48054|yes|
|period|arithmetic|p=6|7|48504|48519|no|
|period|arithmetic|p=9|10|48660|48678|no|

|images/scene.jpg|29860|0|1|29803|3|29763|linear|

## images/scene.jpg

![Formula atlas for images/scene.jpg](formula-atlas-images/images_scene.jpg.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|29860|linear|flagged|a=0; b=0; seed=255|3|29763|29774|1.78|1.78|—|7.9298|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=0; b=0; seed=255|3|29763|29774|yes|
|linear|flagged|a=1; b=1; seed=255|3|29785|29796|no|
|linear|flagged|a=129; b=129; seed=255|3|29904|29915|no|

|images/scene.png|133627|0|3|134237|6|134180|linear, ranks|

## images/scene.png

![Formula atlas for images/scene.png](formula-atlas-images/images_scene.png.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|flagged|a=13; b=239; seed=137|3|65880|65891|0.34|0.34|—|7.9958|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=13; b=239; seed=137|3|65880|65891|yes|
|linear|flagged|a=249; b=57; seed=137|3|65884|65895|no|
|linear|flagged|a=141; b=111; seed=137|3|65888|65899|no|

|1|65536|65536|linear|arithmetic|a=0; b=57; seed=41|3|65695|65706|0.52|0.52|—|7.9836|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=0; b=57; seed=41|3|65695|65706|yes|
|linear|flagged|a=72; b=87; seed=41|3|65857|65868|no|
|linear|flagged|a=196; b=147; seed=41|3|65868|65879|no|

|2|131072|2555|ranks|arithmetic|—|0|2605|2611|0.00|0.70|127.351|7.9255|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|2605|2611|yes|
|linear|arithmetic|a=142; b=136; seed=171|3|2632|2641|no|
|linear|flagged|a=164; b=26; seed=171|3|2646|2655|no|

|mixed/mixed-records.bin|211528|0|4|92313|12|92242|linear, lcg8|

## mixed/mixed-records.bin

![Formula atlas for mixed/mixed-records.bin](formula-atlas-images/mixed_mixed-records.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|arithmetic|a=5; b=0; seed=83|3|28476|28487|46.63|46.63|—|5.1008|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=249; b=0; seed=83|3|28476|28487|no|
|linear|arithmetic|a=5; b=0; seed=83|3|28476|28487|yes|
|linear|arithmetic|a=69; b=0; seed=83|3|28476|28487|no|

|1|65536|65536|linear|arithmetic|a=69; b=0; seed=56|3|28557|28568|46.15|46.15|—|5.1452|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=5; b=0; seed=56|3|28557|28568|no|
|linear|arithmetic|a=69; b=0; seed=56|3|28557|28568|yes|
|ranks|arithmetic|—|0|30511|30519|no|

|2|131072|65536|linear|arithmetic|a=209; b=0; seed=134|3|28627|28638|46.02|46.02|—|5.1354|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=209; b=0; seed=134|3|28627|28638|yes|
|linear|arithmetic|a=5; b=0; seed=134|3|28627|28638|no|
|ranks|arithmetic|—|0|30559|30567|no|

|3|196608|14920|lcg8|arithmetic|a=1; b=0; seed=0|3|6582|6591|45.93|45.93|—|5.0529|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|arithmetic|a=1; b=0; seed=0|3|6582|6591|yes|
|linear|arithmetic|a=69; b=0; seed=0|3|6582|6591|no|
|linear|arithmetic|a=210; b=0; seed=0|3|6760|6769|no|

|mixed/mostly-zeros.bin|524288|0|8|2361|24|2252|linear, period|

## mixed/mostly-zeros.bin

![Formula atlas for mixed/mostly-zeros.bin](formula-atlas-images/mixed_mostly-zeros.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|contextual|a=0; b=0; seed=0|3|263|273|99.69|99.69|—|0.0523|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=0; seed=0|3|263|273|yes|
|period|flagged|p=1|2|266|275|no|
|period|flagged|p=4|5|266|278|no|

|1|65536|65536|linear|contextual|a=0; b=0; seed=0|3|281|291|99.66|99.66|—|0.0562|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=0; seed=0|3|281|291|yes|
|period|flagged|p=2|3|290|300|no|
|period|flagged|p=3|4|290|301|no|

|2|131072|65536|linear|contextual|a=208; b=0; seed=0|3|292|302|99.64|99.64|—|0.0586|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=208; b=0; seed=0|3|292|302|yes|
|period|flagged|p=4|5|291|303|no|
|period|flagged|p=5|6|291|304|no|

|3|196608|65536|linear|contextual|a=0; b=0; seed=0|3|282|292|99.66|99.66|—|0.0563|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=0; seed=0|3|282|292|yes|
|period|flagged|p=1|2|292|301|no|
|period|flagged|p=2|3|292|302|no|

|4|262144|65536|linear|contextual|a=0; b=0; seed=0|3|280|290|99.66|99.66|—|0.0560|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=0; seed=0|3|280|290|yes|
|period|flagged|p=1|2|288|297|no|
|period|flagged|p=4|5|288|300|no|

|5|327680|65536|linear|contextual|a=0; b=0; seed=0|3|280|290|99.66|99.66|—|0.0559|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=0; seed=0|3|280|290|yes|
|period|flagged|p=1|2|292|301|no|
|period|flagged|p=3|4|292|303|no|

|6|393216|65536|period|flagged|p=2|3|291|301|99.66|99.66|—|0.0562|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=2|3|291|301|yes|
|period|flagged|p=4|5|291|303|no|
|linear|contextual|a=224; b=0; seed=0|3|294|304|no|

|7|458752|65536|linear|contextual|a=0; b=0; seed=0|3|283|293|99.66|99.66|—|0.0561|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=0; seed=0|3|283|293|yes|
|period|flagged|p=1|2|291|300|no|
|period|flagged|p=3|4|291|302|no|

|procedural/lcg16-1m.bin|1048576|0|1|40|6|0|lcg16|

## procedural/lcg16-1m.bin

![Formula atlas for procedural/lcg16-1m.bin](formula-atlas-images/procedural_lcg16-1m.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|1048576|lcg16|zero|a=20077; b=12345; seed=19795|6|0|11|100.00|100.00|—|0.0000|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg16|zero|a=20077; b=12345; seed=19795|6|0|11|yes|
|period|flagged|p=1024|1026|460481|461515|no|
|period|flagged|p=512|514|526670|527192|no|

|procedural/period-noise.bin|262144|0|4|4370|1154|3159|period|

## procedural/period-noise.bin

![Formula atlas for procedural/period-noise.bin](formula-atlas-images/procedural_period-noise.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|period|flagged|p=370|372|767|1146|99.01|99.01|—|0.0901|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=370|372|767|1146|yes|
|period|flagged|p=666|668|767|1442|no|
|period|flagged|p=740|742|767|1516|no|

|1|65536|65536|period|flagged|p=444|446|760|1213|99.02|99.02|—|0.0893|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=444|446|760|1213|yes|
|period|flagged|p=518|520|760|1287|no|
|orbit-global|arithmetic|q=[15957, 24655, -12081, -6475]; angle=121.009°; axis=[0.874,-0.428,-0.230]|8|1589|1604|no|

|2|131072|65536|period|flagged|p=222|224|827|1058|98.91|98.91|—|0.0974|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=222|224|827|1058|yes|
|period|flagged|p=555|557|827|1391|no|
|period|flagged|p=740|742|827|1576|no|

|3|196608|65536|period|flagged|p=111|112|805|924|98.95|98.95|—|0.0947|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=111|112|805|924|yes|
|period|flagged|p=518|520|805|1332|no|
|orbit-global|arithmetic|q=[16493, 24843, -12035, -6295]; angle=119.557°; axis=[0.877,-0.425,-0.222]|8|1617|1632|no|

|procedural/random-256k.bin|262144|0|4|263648|12|263575|linear|

## procedural/random-256k.bin

![Formula atlas for procedural/random-256k.bin](formula-atlas-images/procedural_random-256k.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|flagged|a=162; b=211; seed=192|3|65895|65906|0.40|0.40|—|7.9972|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=162; b=211; seed=192|3|65895|65906|yes|
|linear|flagged|a=16; b=52; seed=192|3|65899|65910|no|
|linear|flagged|a=191; b=108; seed=192|3|65904|65915|no|

|1|65536|65536|linear|flagged|a=31; b=197; seed=75|3|65890|65901|0.43|0.43|—|7.9966|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=31; b=197; seed=75|3|65890|65901|yes|
|linear|flagged|a=237; b=250; seed=75|3|65904|65915|no|
|linear|flagged|a=83; b=45; seed=75|3|65904|65915|no|

|2|131072|65536|linear|flagged|a=111; b=81; seed=237|3|65893|65904|0.39|0.39|—|7.9969|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=111; b=81; seed=237|3|65893|65904|yes|
|linear|flagged|a=164; b=222; seed=237|3|65904|65915|no|
|linear|flagged|a=110; b=121; seed=237|3|65905|65916|no|

|3|196608|65536|linear|flagged|a=67; b=124; seed=180|3|65897|65908|0.38|0.38|—|7.9971|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=67; b=124; seed=180|3|65897|65908|yes|
|linear|flagged|a=31; b=181; seed=180|3|65901|65912|no|
|linear|flagged|a=232; b=17; seed=180|3|65904|65915|no|

|procedural/sine-noise.bin|262144|0|4|86211|12|86138|linear|

## procedural/sine-noise.bin

![Formula atlas for procedural/sine-noise.bin](formula-atlas-images/procedural_sine-noise.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|contextual|a=1; b=0; seed=126|3|21565|21576|24.41|24.41|—|2.6283|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=126|3|21565|21576|yes|
|linear|arithmetic|a=129; b=128; seed=126|3|25347|25358|no|
|linear|arithmetic|a=193; b=192; seed=126|3|25347|25358|no|

|1|65536|65536|linear|contextual|a=1; b=0; seed=195|3|21542|21553|24.31|24.31|—|2.6278|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=195|3|21542|21553|yes|
|linear|arithmetic|a=129; b=0; seed=195|3|25335|25346|no|
|linear|arithmetic|a=193; b=129; seed=195|3|25335|25346|no|

|2|131072|65536|linear|contextual|a=1; b=0; seed=26|3|21532|21543|24.82|24.82|—|2.6263|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=26|3|21532|21543|yes|
|linear|arithmetic|a=129; b=128; seed=26|3|25318|25329|no|
|linear|arithmetic|a=193; b=192; seed=26|3|25319|25330|no|

|3|196608|65536|linear|contextual|a=1; b=0; seed=203|3|21499|21510|24.38|24.38|—|2.6212|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=203|3|21499|21510|yes|
|linear|arithmetic|a=129; b=128; seed=203|3|25283|25294|no|
|linear|arithmetic|a=193; b=192; seed=203|3|25283|25294|no|

|procedural/sphere-orbit.bin|131072|0|1|10609|8|10565|orbit-global|

## procedural/sphere-orbit.bin

![Formula atlas for procedural/sphere-orbit.bin](formula-atlas-images/procedural_sphere-orbit.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|131072|orbit-global|arithmetic|q=[28633, 1731, 5857, 14494]; angle=57.560°; axis=[0.110,0.372,0.922]|8|10565|10580|96.96|94.03|3.895|0.6303|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|orbit-global|arithmetic|q=[28633, 1731, 5857, 14494]; angle=57.560°; axis=[0.110,0.372,0.922]|8|10565|10580|yes|
|linear|arithmetic|a=101; b=16; seed=17|3|10704|10714|no|
|linear|arithmetic|a=165; b=208; seed=17|3|10704|10714|no|

|random/random-64k.bin|65536|0|1|65933|3|65893|linear|

## random/random-64k.bin

![Formula atlas for random/random-64k.bin](formula-atlas-images/random_random-64k.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|flagged|a=241; b=208; seed=115|3|65893|65904|0.45|0.45|—|7.9967|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=241; b=208; seed=115|3|65893|65904|yes|
|linear|flagged|a=124; b=129; seed=115|3|65895|65906|no|
|linear|flagged|a=113; b=80; seed=115|3|65904|65915|no|

|structured/events.jsonl|562722|0|9|136198|0|136106|ranks|

## structured/events.jsonl

![Formula atlas for structured/events.jsonl](formula-atlas-images/structured_events.jsonl.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|ranks|arithmetic|—|0|15826|15833|0.00|19.91|3.524|3.1664|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15826|15833|yes|
|orbit|arithmetic|q=[21498, -18349, -15654, -5454]; angle=97.994°; axis=[-0.742,-0.633,-0.221]|8|15830|15845|no|
|orbit-shared|arithmetic|q=[21498, -18349, -15654, -5454]; angle=97.994°; axis=[-0.742,-0.633,-0.221]|8|16442|16458|no|

|1|65536|65536|ranks|arithmetic|—|0|15478|15485|0.00|20.35|3.485|3.1369|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15478|15485|yes|
|orbit|arithmetic|q=[22068, -17359, -15436, -6861]; angle=95.327°; axis=[-0.717,-0.637,-0.283]|8|15486|15501|no|
|orbit-shared|arithmetic|q=[22068, -17359, -15436, -6861]; angle=95.327°; axis=[-0.717,-0.637,-0.283]|8|16075|16090|no|

|2|131072|65536|ranks|arithmetic|—|0|15833|15840|0.00|20.35|3.478|3.1322|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15833|15840|yes|
|orbit|arithmetic|q=[20122, -18525, -16222, -7901]; angle=104.227°; axis=[-0.716,-0.627,-0.306]|8|16007|16022|no|
|orbit-shared|arithmetic|q=[20122, -18525, -16222, -7901]; angle=104.227°; axis=[-0.716,-0.627,-0.306]|8|16627|16643|no|

|3|196608|65536|ranks|arithmetic|—|0|15784|15791|0.00|20.62|3.450|3.1257|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15784|15791|yes|
|orbit|arithmetic|q=[19335, -19504, -16029, -7905]; angle=107.675°; axis=[-0.737,-0.606,-0.299]|8|16372|16387|no|
|orbit-shared|arithmetic|q=[19335, -19504, -16029, -7905]; angle=107.675°; axis=[-0.737,-0.606,-0.299]|8|16939|16955|no|

|4|262144|65536|ranks|arithmetic|—|0|15924|15931|0.00|19.06|3.532|3.1684|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15924|15931|yes|
|orbit|arithmetic|q=[20071, -17690, -18402, -4388]; angle=104.453°; axis=[-0.683,-0.710,-0.169]|8|16868|16884|no|
|orbit-shared|arithmetic|q=[20071, -17690, -18402, -4388]; angle=104.453°; axis=[-0.683,-0.710,-0.169]|8|17422|17438|no|

|5|327680|65536|ranks|arithmetic|—|0|15765|15772|0.00|19.04|3.533|3.1669|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15765|15772|yes|
|orbit|arithmetic|q=[19844, -17465, -18331, -6233]; angle=105.455°; axis=[-0.670,-0.703,-0.239]|8|15844|15859|no|
|orbit-shared|arithmetic|q=[19844, -17465, -18331, -6233]; angle=105.455°; axis=[-0.670,-0.703,-0.239]|8|16519|16535|no|

|6|393216|65536|ranks|arithmetic|—|0|15914|15921|0.00|19.16|3.554|3.1863|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15914|15921|yes|
|orbit|arithmetic|q=[20140, -17666, -17841, -6140]; angle=104.149°; axis=[-0.683,-0.690,-0.238]|8|15993|16008|no|
|orbit-shared|arithmetic|q=[20140, -17666, -17841, -6140]; angle=104.149°; axis=[-0.683,-0.690,-0.238]|8|16666|16682|no|

|7|458752|65536|ranks|arithmetic|—|0|15964|15971|0.00|19.08|3.547|3.1833|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|15964|15971|yes|
|orbit|arithmetic|q=[20632, -17546, -17754, -4992]; angle=101.950°; axis=[-0.689,-0.697,-0.196]|8|15972|15987|no|
|orbit-shared|arithmetic|q=[20632, -17546, -17754, -4992]; angle=101.950°; axis=[-0.689,-0.697,-0.196]|8|16619|16635|no|

|8|524288|38434|ranks|arithmetic|—|0|9618|9625|0.00|19.46|3.812|3.1821|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|9618|9625|yes|
|orbit|arithmetic|q=[18925, -19023, -17335, -7290]; angle=109.441°; axis=[-0.711,-0.648,-0.273]|8|9628|9643|no|
|orbit-shared|arithmetic|q=[18925, -19023, -17335, -7290]; angle=109.441°; axis=[-0.711,-0.648,-0.273]|8|10100|10115|no|

|structured/measurements.csv|675230|0|11|229484|0|229368|ranks|

## structured/measurements.csv

![Formula atlas for structured/measurements.csv](formula-atlas-images/structured_measurements.csv.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|ranks|arithmetic|—|0|22208|22216|0.00|28.55|3.102|3.0794|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22208|22216|yes|
|orbit|arithmetic|q=[17867, -22862, -12452, -8760]; angle=113.914°; axis=[-0.832,-0.453,-0.319]|8|22221|22237|no|
|orbit-shared|arithmetic|q=[17867, -22862, -12452, -8760]; angle=113.914°; axis=[-0.832,-0.453,-0.319]|8|22751|22767|no|

|1|65536|65536|ranks|arithmetic|—|0|22656|22664|0.00|27.68|2.937|3.0635|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22656|22664|yes|
|orbit|arithmetic|q=[4047, -29554, -9608, -9569]; angle=165.811°; axis=[-0.909,-0.295,-0.294]|8|22670|22686|no|
|orbit-shared|arithmetic|q=[4047, -29554, -9608, -9569]; angle=165.811°; axis=[-0.909,-0.295,-0.294]|8|22784|22800|no|

|2|131072|65536|ranks|arithmetic|—|0|22001|22009|0.00|27.46|3.073|3.0930|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22001|22009|yes|
|orbit|arithmetic|q=[16080, -23968, -8927, -12686]; angle=121.221°; axis=[-0.840,-0.313,-0.444]|8|22035|22051|no|
|orbit-shared|arithmetic|q=[16080, -23968, -8927, -12686]; angle=121.221°; axis=[-0.840,-0.313,-0.444]|8|22243|22259|no|

|3|196608|65536|ranks|arithmetic|—|0|21792|21800|0.00|27.43|3.067|3.0867|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|21792|21800|yes|
|orbit|arithmetic|q=[21951, 21913, 7191, 7742]; angle=95.879°; axis=[0.901,0.296,0.318]|8|21809|21825|no|
|orbit-shared|arithmetic|q=[21951, 21913, 7191, 7742]; angle=95.879°; axis=[0.901,0.296,0.318]|8|22113|22129|no|

|4|262144|65536|ranks|arithmetic|—|0|21932|21940|0.00|27.83|3.042|3.0828|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|21932|21940|yes|
|orbit|arithmetic|q=[16941, -24297, -7977, -11520]; angle=117.736°; axis=[-0.866,-0.284,-0.411]|8|21949|21965|no|
|orbit-shared|arithmetic|q=[16941, -24297, -7977, -11520]; angle=117.736°; axis=[-0.866,-0.284,-0.411]|8|22090|22106|no|

|5|327680|65536|ranks|arithmetic|—|0|21990|21998|0.00|28.05|3.044|3.0801|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|21990|21998|yes|
|orbit|arithmetic|q=[1632, 31169, 5841, 8085]; angle=174.290°; axis=[0.952,0.178,0.247]|8|22005|22021|no|
|orbit-shared|arithmetic|q=[1632, 31169, 5841, 8085]; angle=174.290°; axis=[0.952,0.178,0.247]|8|22116|22132|no|

|6|393216|65536|ranks|arithmetic|—|0|21778|21786|0.00|26.92|3.109|3.0955|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|21778|21786|yes|
|orbit|arithmetic|q=[15885, 24884, 9637, 10452]; angle=122.003°; axis=[0.868,0.336,0.365]|8|21793|21809|no|
|orbit-shared|arithmetic|q=[15885, 24884, 9637, 10452]; angle=122.003°; axis=[0.868,0.336,0.365]|8|22100|22116|no|

|7|458752|65536|ranks|arithmetic|—|0|22652|22660|0.00|25.51|3.088|3.1116|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22652|22660|yes|
|orbit|arithmetic|q=[8516, -27200, -10430, -12352]; angle=149.873°; axis=[-0.860,-0.330,-0.390]|8|22662|22678|no|
|orbit-shared|arithmetic|q=[8516, -27200, -10430, -12352]; angle=149.873°; axis=[-0.860,-0.330,-0.390]|8|22964|22980|no|

|8|524288|65536|ranks|arithmetic|—|0|22621|22629|0.00|24.28|3.081|3.1111|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22621|22629|yes|
|orbit|arithmetic|q=[32756, -823, 13, 157]; angle=2.931°; axis=[-0.982,0.016,0.187]|8|22621|22637|no|
|orbit-shared|arithmetic|q=[32756, -823, 13, 157]; angle=2.931°; axis=[-0.982,0.016,0.187]|8|22764|22780|no|

|9|589824|65536|ranks|arithmetic|—|0|22636|22644|0.00|26.12|3.009|3.0850|

Лучшие альтернативы блока 9 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22636|22644|yes|
|orbit|arithmetic|q=[21486, -19118, -10020, -12088]; angle=98.051°; axis=[-0.773,-0.405,-0.489]|8|22650|22666|no|
|orbit-shared|arithmetic|q=[21486, -19118, -10020, -12088]; angle=98.051°; axis=[-0.773,-0.405,-0.489]|8|22766|22782|no|

|10|655360|19870|ranks|arithmetic|—|0|7102|7109|0.00|25.61|3.622|3.1332|

Лучшие альтернативы блока 10 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|7102|7109|yes|
|orbit|arithmetic|q=[17037, 25586, 9267, 6553]; angle=117.345°; axis=[0.914,0.331,0.234]|8|7100|7115|no|
|orbit-shared|arithmetic|q=[17037, 25586, 9267, 6553]; angle=117.345°; axis=[0.914,0.331,0.234]|8|7182|7197|no|

|structured/telemetry.sqlite|294912|0|5|154396|9|154319|linear, ranks|

## structured/telemetry.sqlite

![Formula atlas for structured/telemetry.sqlite](formula-atlas-images/structured_telemetry.sqlite.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|arithmetic|a=69; b=0; seed=83|3|30009|30020|33.51|33.51|—|5.7654|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=69; b=0; seed=83|3|30009|30020|yes|
|linear|arithmetic|a=39; b=0; seed=83|3|30010|30021|no|
|ranks|arithmetic|—|0|30045|30053|no|

|1|65536|65536|linear|arithmetic|a=215; b=48; seed=13|3|40754|40765|9.31|9.31|—|7.1266|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=215; b=48; seed=13|3|40754|40765|yes|
|linear|arithmetic|a=87; b=176; seed=13|3|40754|40765|no|
|ranks|arithmetic|—|0|41224|41232|no|

|2|131072|65536|linear|arithmetic|a=215; b=48; seed=13|3|40698|40709|9.15|9.15|—|7.1325|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=215; b=48; seed=13|3|40698|40709|yes|
|linear|arithmetic|a=87; b=176; seed=13|3|40699|40710|no|
|ranks|arithmetic|—|0|41188|41196|no|

|3|196608|65536|ranks|arithmetic|—|0|30444|30452|0.00|54.50|35.846|4.0096|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|30444|30452|yes|
|linear|arithmetic|a=171; b=0; seed=13|3|36814|36825|no|
|linear|arithmetic|a=205; b=53; seed=13|3|36814|36825|no|

|4|262144|32768|ranks|arithmetic|—|0|12414|12421|0.00|65.54|29.195|3.2565|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|12414|12421|yes|
|linear|arithmetic|a=171; b=0; seed=10|3|15208|15218|no|
|linear|arithmetic|a=205; b=53; seed=10|3|15208|15218|no|

|text/natural-en.txt|757471|0|12|361838|21|361692|ranks, linear|

## text/natural-en.txt

![Formula atlas for text/natural-en.txt](formula-atlas-images/text_natural-en.txt.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|ranks|arithmetic|—|0|32893|32901|0.00|22.33|7.715|4.1464|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|32893|32901|yes|
|linear|contextual|a=0; b=32; seed=84|3|33878|33889|no|
|linear|arithmetic|a=192; b=32; seed=84|3|34508|34519|no|

|1|65536|65536|linear|arithmetic|a=255; b=215; seed=115|3|29593|29604|5.34|5.34|—|6.2591|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=255; b=215; seed=115|3|29593|29604|yes|
|linear|arithmetic|a=230; b=180; seed=115|3|29743|29754|no|
|ranks|arithmetic|—|0|33562|33570|no|

|2|131072|65536|ranks|arithmetic|—|0|33845|33853|0.00|15.50|7.610|4.2530|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|33845|33853|yes|
|orbit|arithmetic|q=[13058, 2824, -29561, 4619]; angle=133.030°; axis=[0.094,-0.984,0.154]|8|33861|33877|no|
|orbit-shared|arithmetic|q=[13058, 2824, -29561, 4619]; angle=133.030°; axis=[0.094,-0.984,0.154]|8|34233|34249|no|

|3|196608|65536|linear|arithmetic|a=255; b=215; seed=105|3|29648|29659|5.31|5.31|—|6.1977|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=255; b=215; seed=105|3|29648|29659|yes|
|linear|arithmetic|a=230; b=180; seed=105|3|29762|29773|no|
|ranks|arithmetic|—|0|33729|33737|no|

|4|262144|65536|ranks|arithmetic|—|0|33810|33818|0.00|15.76|7.504|4.2455|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|33810|33818|yes|
|linear|arithmetic|a=192; b=32; seed=77|3|35246|35257|no|
|linear|arithmetic|a=64; b=32; seed=77|3|35246|35257|no|

|5|327680|65536|linear|arithmetic|a=137; b=84; seed=97|3|29549|29560|4.73|4.73|—|7.0587|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=137; b=84; seed=97|3|29549|29560|yes|
|linear|arithmetic|a=230; b=180; seed=97|3|29657|29668|no|
|ranks|arithmetic|—|0|33603|33611|no|

|6|393216|65536|linear|arithmetic|a=255; b=215; seed=101|3|29901|29912|5.34|5.34|—|6.2092|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=255; b=215; seed=101|3|29901|29912|yes|
|linear|arithmetic|a=230; b=180; seed=101|3|30005|30016|no|
|ranks|arithmetic|—|0|33971|33979|no|

|7|458752|65536|linear|arithmetic|a=255; b=215; seed=32|3|29451|29462|5.82|5.82|—|6.1172|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=255; b=215; seed=32|3|29451|29462|yes|
|ranks|arithmetic|—|0|33648|33656|no|
|orbit|arithmetic|q=[12030, 2260, -30252, 2947]; angle=136.922°; axis=[0.074,-0.993,0.097]|8|33676|33692|no|

|8|524288|65536|ranks|arithmetic|—|0|33891|33899|0.00|15.91|7.616|4.2602|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|33891|33899|yes|
|orbit|arithmetic|q=[13255, 1756, -29880, 1451]; angle=132.278°; axis=[0.059,-0.997,0.048]|8|33938|33954|no|
|orbit-shared|arithmetic|q=[13255, 1756, -29880, 1451]; angle=132.278°; axis=[0.059,-0.997,0.048]|8|34316|34332|no|

|9|589824|65536|linear|arithmetic|a=107; b=233; seed=153|3|29772|29783|5.23|5.23|—|6.9828|

Лучшие альтернативы блока 9 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=107; b=233; seed=153|3|29772|29783|yes|
|linear|arithmetic|a=230; b=180; seed=153|3|29885|29896|no|
|ranks|arithmetic|—|0|33817|33825|no|

|10|655360|65536|linear|arithmetic|a=255; b=215; seed=100|3|29696|29707|4.91|4.91|—|6.2521|

Лучшие альтернативы блока 10 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=255; b=215; seed=100|3|29696|29707|yes|
|linear|arithmetic|a=230; b=180; seed=100|3|29831|29842|no|
|ranks|arithmetic|—|0|33695|33703|no|

|11|720896|36575|ranks|arithmetic|—|0|19643|19651|0.00|16.50|9.439|4.3265|

Лучшие альтернативы блока 11 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|19643|19651|yes|
|linear|arithmetic|a=192; b=32; seed=111|3|20416|20427|no|
|linear|arithmetic|a=64; b=32; seed=111|3|20416|20427|no|

|text/russian-synthetic.txt|1534745|0|24|528868|19|528629|ranks, orbit, linear|

## text/russian-synthetic.txt

![Formula atlas for text/russian-synthetic.txt](formula-atlas-images/text_russian-synthetic.txt.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|ranks|arithmetic|—|0|22547|22555|0.00|29.53|3.908|3.3666|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22547|22555|yes|
|orbit|arithmetic|q=[10177, -15704, -26894, 479]; angle=143.811°; axis=[-0.504,-0.863,0.015]|8|22576|22592|no|
|orbit-shared|arithmetic|q=[10177, -15704, -26894, 479]; angle=143.811°; axis=[-0.504,-0.863,0.015]|8|23025|23041|no|

|1|65536|65536|ranks|arithmetic|—|0|22561|22569|0.00|29.00|3.911|3.3682|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22561|22569|yes|
|orbit|arithmetic|q=[10799, -16136, -26390, 518]; angle=141.515°; axis=[-0.522,-0.853,0.017]|8|22632|22648|no|
|linear|contextual|a=0; b=208; seed=208|3|23074|23085|no|

|2|131072|65536|ranks|arithmetic|—|0|22523|22531|0.00|28.88|3.899|3.3652|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22523|22531|yes|
|orbit|arithmetic|q=[7923, -16203, -27356, -167]; angle=152.015°; axis=[-0.510,-0.860,-0.005]|8|22531|22547|no|
|orbit-shared|arithmetic|q=[7923, -16203, -27356, -167]; angle=152.015°; axis=[-0.510,-0.860,-0.005]|8|23026|23042|no|

|3|196608|65536|ranks|arithmetic|—|0|22533|22541|0.00|29.09|3.907|3.3666|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22533|22541|yes|
|orbit|arithmetic|q=[10169, -16569, -26339, 1418]; angle=143.841°; axis=[-0.532,-0.846,0.046]|8|22607|22623|no|
|linear|contextual|a=0; b=208; seed=209|3|23043|23054|no|

|4|262144|65536|ranks|arithmetic|—|0|22554|22562|0.00|28.94|3.909|3.3679|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22554|22562|yes|
|orbit|arithmetic|q=[9105, -16440, -26822, -1033]; angle=147.733°; axis=[-0.522,-0.852,-0.033]|8|22566|22582|no|
|orbit-shared|arithmetic|q=[9105, -16440, -26822, -1033]; angle=147.733°; axis=[-0.522,-0.852,-0.033]|8|23104|23120|no|

|5|327680|65536|ranks|arithmetic|—|0|22556|22564|0.00|29.35|3.911|3.3648|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22556|22564|yes|
|orbit|arithmetic|q=[7896, -15242, -27902, -690]; angle=152.112°; axis=[-0.479,-0.877,-0.022]|8|22585|22601|no|
|linear|contextual|a=0; b=208; seed=208|3|23085|23096|no|

|6|393216|65536|ranks|arithmetic|—|0|22558|22566|0.00|29.21|3.892|3.3617|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22558|22566|yes|
|orbit|arithmetic|q=[9857, -14690, -27580, 216]; angle=144.986°; axis=[-0.470,-0.883,0.007]|8|22618|22634|no|
|orbit-shared|arithmetic|q=[9857, -14690, -27580, 216]; angle=144.986°; axis=[-0.470,-0.883,0.007]|8|23037|23053|no|

|7|458752|65536|ranks|arithmetic|—|0|22516|22524|0.00|29.25|3.879|3.3566|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22516|22524|yes|
|linear|contextual|a=0; b=208; seed=32|3|23099|23110|no|
|orbit|arithmetic|q=[10152, -15622, -26954, -215]; angle=143.903°; axis=[-0.501,-0.865,-0.007]|8|23475|23491|no|

|8|524288|65536|orbit|arithmetic|q=[7240, -14203, -28627, 121]; angle=154.470°; axis=[-0.444,-0.896,0.004]|8|22543|22559|0.10|29.61|3.892|3.3640|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|orbit|arithmetic|q=[7240, -14203, -28627, 121]; angle=154.470°; axis=[-0.444,-0.896,0.004]|8|22543|22559|yes|
|ranks|arithmetic|—|0|22555|22563|no|
|orbit-shared|arithmetic|q=[7240, -14203, -28627, 121]; angle=154.470°; axis=[-0.444,-0.896,0.004]|8|23023|23039|no|

|9|589824|65536|ranks|arithmetic|—|0|22558|22566|0.00|29.17|3.895|3.3625|

Лучшие альтернативы блока 9 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22558|22566|yes|
|orbit|arithmetic|q=[9240, -15670, -27226, 1228]; angle=147.242°; axis=[-0.498,-0.866,0.039]|8|22560|22576|no|
|linear|contextual|a=0; b=208; seed=208|3|23071|23082|no|

|10|655360|65536|ranks|arithmetic|—|0|22567|22575|0.00|29.42|3.908|3.3669|

Лучшие альтернативы блока 10 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22567|22575|yes|
|orbit|arithmetic|q=[7601, -14627, -28316, 422]; angle=153.174°; axis=[-0.459,-0.888,0.013]|8|22693|22709|no|
|linear|contextual|a=0; b=208; seed=184|3|23070|23081|no|

|11|720896|65536|ranks|arithmetic|—|0|22585|22593|0.00|29.28|3.909|3.3656|

Лучшие альтернативы блока 11 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22585|22593|yes|
|orbit|arithmetic|q=[6370, -17265, -27095, 944]; angle=157.580°; axis=[-0.537,-0.843,0.029]|8|22592|22608|no|
|linear|contextual|a=0; b=208; seed=208|3|23149|23160|no|

|12|786432|65536|ranks|arithmetic|—|0|22567|22575|0.00|29.26|3.906|3.3618|

Лучшие альтернативы блока 12 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22567|22575|yes|
|orbit|arithmetic|q=[6177, -15793, -28036, 286]; angle=158.268°; axis=[-0.491,-0.871,0.009]|8|22841|22857|no|
|linear|contextual|a=0; b=208; seed=129|3|23088|23099|no|

|13|851968|65536|ranks|arithmetic|—|0|22543|22551|0.00|28.96|3.915|3.3673|

Лучшие альтернативы блока 13 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22543|22551|yes|
|orbit|arithmetic|q=[7923, -15863, -27555, -135]; angle=152.015°; axis=[-0.499,-0.867,-0.004]|8|22553|22569|no|
|orbit-shared|arithmetic|q=[7923, -15863, -27555, -135]; angle=152.015°; axis=[-0.499,-0.867,-0.004]|8|23058|23074|no|

|14|917504|65536|ranks|arithmetic|—|0|22592|22600|0.00|29.47|3.913|3.3689|

Лучшие альтернативы блока 14 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22592|22600|yes|
|orbit|arithmetic|q=[8239, -14879, -27975, -1337]; angle=150.874°; axis=[-0.469,-0.882,-0.042]|8|22602|22618|no|
|orbit-shared|arithmetic|q=[8239, -14879, -27975, -1337]; angle=150.874°; axis=[-0.469,-0.882,-0.042]|8|23061|23077|no|

|15|983040|65536|ranks|arithmetic|—|0|22584|22592|0.00|29.35|3.906|3.3644|

Лучшие альтернативы блока 15 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22584|22592|yes|
|orbit|arithmetic|q=[8517, -15641, -27479, 1191]; angle=149.869°; axis=[-0.494,-0.868,0.038]|8|22595|22611|no|
|orbit-shared|arithmetic|q=[8517, -15641, -27479, 1191]; angle=149.869°; axis=[-0.494,-0.868,0.038]|8|23000|23016|no|

|16|1048576|65536|ranks|arithmetic|—|0|22576|22584|0.00|29.15|3.914|3.3652|

Лучшие альтернативы блока 16 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22576|22584|yes|
|orbit|arithmetic|q=[8505, -14237, -28254, -617]; angle=149.912°; axis=[-0.450,-0.893,-0.019]|8|22617|22633|no|
|orbit-shared|arithmetic|q=[8505, -14237, -28254, -617]; angle=149.912°; axis=[-0.450,-0.893,-0.019]|8|23098|23114|no|

|17|1114112|65536|orbit|arithmetic|q=[8577, -16378, -27029, 1140]; angle=149.651°; axis=[-0.518,-0.855,0.036]|8|22528|22544|0.00|29.33|3.866|3.3550|

Лучшие альтернативы блока 17 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|orbit|arithmetic|q=[8577, -16378, -27029, 1140]; angle=149.651°; axis=[-0.518,-0.855,0.036]|8|22528|22544|yes|
|ranks|arithmetic|—|0|22546|22554|no|
|orbit-shared|arithmetic|q=[8577, -16378, -27029, 1140]; angle=149.651°; axis=[-0.518,-0.855,0.036]|8|22966|22982|no|

|18|1179648|65536|ranks|arithmetic|—|0|22593|22601|0.00|29.03|3.911|3.3663|

Лучшие альтернативы блока 18 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22593|22601|yes|
|orbit|arithmetic|q=[11012, -15227, -26842, 278]; angle=140.725°; axis=[-0.493,-0.870,0.009]|8|22602|22618|no|
|linear|contextual|a=0; b=208; seed=209|3|23105|23116|no|

|19|1245184|65536|ranks|arithmetic|—|0|22589|22597|0.00|29.25|3.920|3.3664|

Лучшие альтернативы блока 19 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22589|22597|yes|
|orbit|arithmetic|q=[8468, -15452, -27626, -41]; angle=150.046°; axis=[-0.488,-0.873,-0.001]|8|22617|22633|no|
|linear|contextual|a=0; b=208; seed=208|3|23117|23128|no|

|20|1310720|65536|ranks|arithmetic|—|0|22561|22569|0.00|29.42|3.912|3.3655|

Лучшие альтернативы блока 20 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22561|22569|yes|
|orbit|arithmetic|q=[10828, -15721, -26585, 1576]; angle=141.407°; axis=[-0.508,-0.860,0.051]|8|22572|22588|no|
|orbit-shared|arithmetic|q=[10828, -15721, -26585, 1576]; angle=141.407°; axis=[-0.508,-0.860,0.051]|8|23028|23044|no|

|21|1376256|65536|ranks|arithmetic|—|0|22576|22584|0.00|29.52|3.926|3.3694|

Лучшие альтернативы блока 21 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22576|22584|yes|
|orbit|arithmetic|q=[11368, -15128, -26750, -134]; angle=139.400°; axis=[-0.492,-0.870,-0.004]|8|22587|22603|no|
|linear|contextual|a=0; b=208; seed=208|3|23131|23142|no|

|22|1441792|65536|ranks|arithmetic|—|0|22587|22595|0.00|29.22|3.920|3.3689|

Лучшие альтернативы блока 22 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|22587|22595|yes|
|orbit|arithmetic|q=[10612, -14927, -27142, 1255]; angle=142.207°; axis=[-0.481,-0.876,0.040]|8|22826|22842|no|
|linear|contextual|a=0; b=208; seed=181|3|23094|23105|no|

|23|1507328|27417|linear|contextual|a=0; b=208; seed=208|3|9732|9742|31.28|31.28|—|4.1071|

Лучшие альтернативы блока 23 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=208; seed=208|3|9732|9742|yes|
|ranks|arithmetic|—|0|9981|9988|no|
|orbit|arithmetic|q=[6378, -16600, -27517, 521]; angle=157.552°; axis=[-0.516,-0.856,0.016]|8|10003|10018|no|

|text/source-code.txt|73405|0|2|33147|6|33098|linear|

## text/source-code.txt

![Formula atlas for text/source-code.txt](formula-atlas-images/text_source-code.txt.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|arithmetic|a=1; b=0; seed=10|3|29229|29240|18.40|18.40|—|6.1579|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=1; b=0; seed=10|3|29229|29240|yes|
|ranks|arithmetic|—|0|29789|29797|no|
|orbit|arithmetic|q=[27509, -9121, 5190, -14381]; angle=65.819°; axis=[-0.512,0.292,-0.808]|8|29906|29922|no|

|1|65536|7869|linear|contextual|a=0; b=208; seed=97|3|3869|3878|22.92|22.92|—|5.0362|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=208; seed=97|3|3869|3878|yes|
|ranks|arithmetic|—|0|4157|4163|no|
|orbit-global|arithmetic|q=[4790, -14339, -29068, -382]; angle=163.188°; axis=[-0.442,-0.897,-0.012]|8|4149|4163|no|

|video/moving-160x120-32f.yuv|921600|0|15|43003|44|42828|linear, lcg8, period|

## video/moving-160x120-32f.yuv

![Formula atlas for video/moving-160x120-32f.yuv](formula-atlas-images/video_moving-160x120-32f.yuv.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|contextual|a=1; b=0; seed=45|3|3243|3253|72.14|72.14|—|0.9530|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=45|3|3243|3253|yes|
|linear|contextual|a=129; b=0; seed=45|3|5128|5138|no|
|ranks|arithmetic|—|0|6616|6623|no|

|1|65536|65536|linear|contextual|a=1; b=0; seed=101|3|3277|3287|72.37|72.37|—|0.9537|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=101|3|3277|3287|yes|
|linear|contextual|a=129; b=0; seed=101|3|5167|5177|no|
|ranks|arithmetic|—|0|6670|6677|no|

|2|131072|65536|linear|contextual|a=1; b=0; seed=87|3|2891|2901|74.69|74.69|—|0.9013|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=87|3|2891|2901|yes|
|linear|contextual|a=129; b=128; seed=87|3|6202|6212|no|
|ranks|arithmetic|—|0|6213|6220|no|

|3|196608|65536|lcg8|contextual|a=1; b=0; seed=97|3|2852|2862|74.99|74.99|—|0.8953|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|contextual|a=1; b=0; seed=97|3|2852|2862|yes|
|linear|contextual|a=1; b=0; seed=97|3|2852|2862|no|
|linear|contextual|a=129; b=128; seed=97|3|6123|6133|no|

|4|262144|65536|linear|contextual|a=1; b=0; seed=78|3|3323|3333|72.83|72.83|—|0.9468|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=78|3|3323|3333|yes|
|ranks|arithmetic|—|0|6595|6602|no|
|linear|contextual|a=129; b=0; seed=78|3|6599|6609|no|

|5|327680|65536|linear|flagged|a=1; b=0; seed=64|3|3170|3180|71.69|71.69|—|0.9475|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|flagged|a=1; b=0; seed=64|3|3170|3180|yes|
|linear|contextual|a=129; b=0; seed=64|3|6241|6251|no|
|ranks|arithmetic|—|0|6699|6706|no|

|6|393216|65536|linear|contextual|a=1; b=0; seed=121|3|2693|2703|76.66|76.66|—|0.8640|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=121|3|2693|2703|yes|
|ranks|arithmetic|—|0|5818|5825|no|
|orbit|arithmetic|q=[32755, 355, -481, 631]; angle=3.040°; axis=[0.408,-0.553,0.726]|8|5818|5833|no|

|7|458752|65536|lcg8|contextual|a=1; b=0; seed=157|3|3080|3090|73.25|73.25|—|0.9293|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|contextual|a=1; b=0; seed=157|3|3080|3090|yes|
|linear|contextual|a=1; b=0; seed=157|3|3080|3090|no|
|ranks|arithmetic|—|0|6266|6273|no|

|8|524288|65536|linear|contextual|a=1; b=0; seed=111|3|3334|3344|72.61|72.61|—|0.9550|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=111|3|3334|3344|yes|
|ranks|arithmetic|—|0|6436|6443|no|
|orbit|arithmetic|q=[32748, 626, -412, 812]; angle=3.865°; axis=[0.567,-0.373,0.735]|8|6436|6451|no|

|9|589824|65536|linear|contextual|a=1; b=0; seed=98|3|3000|3010|73.32|73.32|—|0.9236|

Лучшие альтернативы блока 9 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=98|3|3000|3010|yes|
|ranks|arithmetic|—|0|6136|6143|no|
|orbit|arithmetic|q=[32748, 379, -809, 665]; angle=3.896°; axis=[0.340,-0.726,0.597]|8|6136|6151|no|

|10|655360|65536|lcg8|contextual|a=1; b=0; seed=101|3|2722|2732|76.34|76.34|—|0.8701|

Лучшие альтернативы блока 10 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|contextual|a=1; b=0; seed=101|3|2722|2732|yes|
|linear|contextual|a=1; b=0; seed=101|3|2722|2732|no|
|ranks|arithmetic|—|0|5831|5838|no|

|11|720896|65536|linear|contextual|a=1; b=0; seed=88|3|3266|3276|72.42|72.42|—|0.9499|

Лучшие альтернативы блока 11 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=88|3|3266|3276|yes|
|ranks|arithmetic|—|0|6234|6241|no|
|orbit|arithmetic|q=[32753, 419, -554, 645]; angle=3.315°; axis=[0.442,-0.584,0.680]|8|6234|6249|no|

|12|786432|65536|linear|contextual|a=1; b=0; seed=75|3|3176|3186|71.59|71.59|—|0.9501|

Лучшие альтернативы блока 12 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=75|3|3176|3186|yes|
|ranks|arithmetic|—|0|6461|6468|no|
|orbit|arithmetic|q=[32748, 608, -529, 758]; angle=3.870°; axis=[0.550,-0.478,0.685]|8|6461|6476|no|

|13|851968|65536|linear|contextual|a=1; b=0; seed=131|3|2801|2811|74.65|74.65|—|0.8939|

Лучшие альтернативы блока 13 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=1; b=0; seed=131|3|2801|2811|yes|
|ranks|arithmetic|—|0|5854|5861|no|
|orbit|arithmetic|q=[32751, 474, -611, 682]; angle=3.606°; axis=[0.460,-0.593,0.661]|8|5854|5869|no|

|14|917504|4096|period|zero|p=1|2|0|6|100.00|100.00|—|0.0000|

Лучшие альтернативы блока 14 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|zero|p=1|2|0|6|yes|
|lcg8|zero|a=0; b=154; seed=154|3|0|7|no|
|lcg8|zero|a=1; b=0; seed=154|3|0|7|no|

|video/moving-ffv1.mkv|38286|0|1|19642|3|19602|linear|

## video/moving-ffv1.mkv

![Formula atlas for video/moving-ffv1.mkv](formula-atlas-images/video_moving-ffv1.mkv.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|38286|linear|contextual|a=0; b=255; seed=26|3|19602|19613|48.33|48.33|—|4.6798|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|contextual|a=0; b=255; seed=26|3|19602|19613|yes|
|linear|contextual|a=128; b=127; seed=26|3|19888|19899|no|
|ranks|arithmetic|—|0|20102|20110|no|

|video/moving-h264.mp4|6003|0|1|5357|2|5320|period|

## video/moving-h264.mp4

![Formula atlas for video/moving-h264.mp4](formula-atlas-images/video_moving-h264.mp4.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|6003|period|flagged|p=1|2|5320|5328|15.21|15.21|—|7.2300|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=1|2|5320|5328|yes|
|linear|contextual|a=0; b=0; seed=0|3|5319|5328|no|
|period|flagged|p=2|3|5320|5329|no|

