# SferaPi formula atlas

Сформирован: 2026-12-19T12:40:19.614120019Z

**Общий formula atlas:** generator-assisted family 12 не подгоняется и не участвует в выборе кандидатов. Для неё используется отдельный `formula-oracle-report`.

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|marktext.bmp|1811574|0|28|460893|75|460583|linear, ranks|

## marktext.bmp

![Formula atlas for marktext.bmp](graphic-screenshot-marktext-atlas-images/marktext.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|arithmetic|a=1; b=10; seed=66|3|41431|41442|2.28|2.28|—|7.1146|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=1; b=10; seed=66|3|41431|41442|yes|
|linear|arithmetic|a=3; b=104; seed=66|3|41431|41442|no|
|ar2|arithmetic|a1=2514; a2=2183; b=1702318; seeds=66,77|10|45347|45365|no|

|1|65536|65536|linear|arithmetic|a=1; b=39; seed=211|3|47832|47843|1.84|1.84|—|7.2220|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=1; b=39; seed=211|3|47832|47843|yes|
|ranks|arithmetic|—|0|49803|49811|no|
|ar2|arithmetic|a1=2299; a2=2189; b=1738849; seeds=211,221|10|50034|50052|no|

|2|131072|65536|ranks|arithmetic|—|0|32312|32320|0.00|50.14|23.143|4.1023|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|32312|32320|yes|
|linear|arithmetic|a=49; b=75; seed=188|3|33042|33053|no|
|linear|arithmetic|a=198; b=30; seed=188|3|34618|34629|no|

|3|196608|65536|linear|arithmetic|a=49; b=75; seed=62|3|7779|7789|43.43|43.43|—|3.3826|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=69; seed=62|3|7779|7789|no|
|linear|arithmetic|a=49; b=75; seed=62|3|7779|7789|yes|
|linear|arithmetic|a=2; b=187; seed=62|3|8079|8089|no|

|4|262144|65536|linear|arithmetic|a=49; b=75; seed=121|3|6786|6796|42.98|42.98|—|3.3198|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=69; seed=121|3|6786|6796|no|
|linear|arithmetic|a=49; b=75; seed=121|3|6786|6796|yes|
|linear|arithmetic|a=198; b=30; seed=121|3|7419|7429|no|

|5|327680|65536|linear|arithmetic|a=49; b=75; seed=52|3|6815|6825|41.82|41.82|—|3.4431|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=69; seed=52|3|6815|6825|no|
|linear|arithmetic|a=49; b=75; seed=52|3|6815|6825|yes|
|linear|arithmetic|a=198; b=30; seed=52|3|7699|7709|no|

|6|393216|65536|linear|arithmetic|a=49; b=75; seed=63|3|7360|7370|41.02|41.02|—|3.5327|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=63|3|7360|7370|yes|
|linear|arithmetic|a=130; b=66; seed=63|3|8222|8232|no|
|linear|arithmetic|a=2; b=194; seed=63|3|8222|8232|no|

|7|458752|65536|linear|arithmetic|a=49; b=75; seed=55|3|6592|6602|43.41|43.41|—|3.3017|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=69; seed=55|3|6592|6602|no|
|linear|arithmetic|a=49; b=75; seed=55|3|6592|6602|yes|
|linear|arithmetic|a=2; b=194; seed=55|3|7194|7204|no|

|8|524288|65536|linear|arithmetic|a=1; b=249; seed=158|3|7140|7150|24.00|24.00|—|3.5521|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=122; seed=158|3|7140|7150|no|
|linear|arithmetic|a=1; b=249; seed=158|3|7140|7150|yes|
|linear|arithmetic|a=49; b=75; seed=158|3|7140|7150|no|

|9|589824|65536|linear|arithmetic|a=157; b=169; seed=76|3|8694|8704|35.57|35.57|—|3.9762|

Лучшие альтернативы блока 9 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=157; b=169; seed=76|3|8694|8704|yes|
|linear|arithmetic|a=1; b=249; seed=76|3|8694|8704|no|
|linear|arithmetic|a=129; b=249; seed=76|3|8695|8705|no|

|10|655360|65536|linear|arithmetic|a=157; b=169; seed=69|3|11368|11378|32.21|32.21|—|4.3895|

Лучшие альтернативы блока 10 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=249; seed=69|3|11368|11378|no|
|linear|arithmetic|a=157; b=169; seed=69|3|11368|11378|yes|
|linear|arithmetic|a=1; b=249; seed=69|3|11368|11378|no|

|11|720896|65536|linear|arithmetic|a=157; b=169; seed=52|3|13817|13827|30.41|30.41|—|4.6624|

Лучшие альтернативы блока 11 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=249; seed=52|3|13817|13827|no|
|linear|arithmetic|a=157; b=169; seed=52|3|13817|13827|yes|
|linear|arithmetic|a=1; b=249; seed=52|3|13817|13827|no|

|12|786432|65536|linear|arithmetic|a=1; b=249; seed=89|3|10313|10323|22.74|22.74|—|3.7910|

Лучшие альтернативы блока 12 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=122; seed=89|3|10313|10323|no|
|linear|arithmetic|a=1; b=249; seed=89|3|10313|10323|yes|
|linear|arithmetic|a=49; b=75; seed=89|3|10313|10323|no|

|13|851968|65536|ranks|arithmetic|—|0|10363|10370|0.00|85.49|7.734|1.4870|

Лучшие альтернативы блока 13 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|10363|10370|yes|
|orbit|arithmetic|q=[17864, -9560, -4481, -25359]; angle=113.926°; axis=[-0.348,-0.163,-0.923]|8|10482|10497|no|
|linear|arithmetic|a=1; b=250; seed=57|3|10704|10714|no|

|14|917504|65536|linear|arithmetic|a=49; b=75; seed=52|3|12552|12562|38.11|38.11|—|4.2748|

Лучшие альтернативы блока 14 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=69; seed=52|3|12552|12562|no|
|linear|arithmetic|a=49; b=75; seed=52|3|12552|12562|yes|
|linear|arithmetic|a=2; b=194; seed=52|3|13126|13136|no|

|15|983040|65536|linear|arithmetic|a=1; b=250; seed=63|3|19324|19335|17.05|17.05|—|4.3509|

Лучшие альтернативы блока 15 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=1; b=250; seed=63|3|19324|19335|yes|
|ranks|arithmetic|—|0|19348|19356|no|
|orbit|arithmetic|q=[24608, 6722, -16993, -9196]; angle=79.476°; axis=[0.329,-0.831,-0.450]|8|19431|19447|no|

|16|1048576|65536|ranks|arithmetic|—|0|11780|11787|0.00|77.38|6.030|1.7002|

Лучшие альтернативы блока 16 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ranks|arithmetic|—|0|11780|11787|yes|
|linear|arithmetic|a=1; b=250; seed=55|3|11816|11826|no|
|linear|arithmetic|a=49; b=75; seed=55|3|11816|11826|no|

|17|1114112|65536|linear|arithmetic|a=49; b=75; seed=52|3|8836|8846|39.66|39.66|—|3.7259|

Лучшие альтернативы блока 17 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=52|3|8836|8846|yes|
|linear|arithmetic|a=85; b=78; seed=52|3|8836|8846|no|
|linear|arithmetic|a=2; b=187; seed=52|3|9384|9394|no|

|18|1179648|65536|linear|arithmetic|a=49; b=75; seed=63|3|19164|19175|23.03|23.03|—|5.4952|

Лучшие альтернативы блока 18 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=63|3|19164|19175|yes|
|linear|arithmetic|a=85; b=78; seed=63|3|19164|19175|no|
|linear|arithmetic|a=2; b=194; seed=63|3|20194|20205|no|

|19|1245184|65536|linear|arithmetic|a=49; b=75; seed=55|3|13461|13471|31.44|31.44|—|4.6538|

Лучшие альтернативы блока 19 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=55|3|13461|13471|yes|
|linear|arithmetic|a=85; b=78; seed=55|3|13461|13471|no|
|linear|arithmetic|a=2; b=187; seed=55|3|14451|14461|no|

|20|1310720|65536|linear|arithmetic|a=49; b=75; seed=49|3|18943|18954|23.30|23.30|—|5.4539|

Лучшие альтернативы блока 20 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=1; b=250; seed=49|3|18943|18954|no|
|linear|arithmetic|a=49; b=75; seed=49|3|18943|18954|yes|
|linear|arithmetic|a=2; b=194; seed=49|3|20278|20289|no|

|21|1376256|65536|linear|arithmetic|a=49; b=75; seed=63|3|8109|8119|39.74|39.74|—|3.7173|

Лучшие альтернативы блока 21 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=63|3|8109|8119|yes|
|linear|arithmetic|a=85; b=78; seed=63|3|8109|8119|no|
|linear|arithmetic|a=2; b=187; seed=63|3|8693|8703|no|

|22|1441792|65536|linear|arithmetic|a=49; b=75; seed=90|3|17750|17761|23.99|23.99|—|5.3915|

Лучшие альтернативы блока 22 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=90|3|17750|17761|yes|
|linear|arithmetic|a=130; b=66; seed=90|3|19548|19559|no|
|linear|arithmetic|a=2; b=194; seed=90|3|19548|19559|no|

|23|1507328|65536|linear|arithmetic|a=49; b=75; seed=52|3|14277|14287|29.41|29.41|—|5.0043|

Лучшие альтернативы блока 23 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=52|3|14277|14287|yes|
|linear|arithmetic|a=130; b=66; seed=52|3|14483|14493|no|
|linear|arithmetic|a=2; b=194; seed=52|3|14483|14493|no|

|24|1572864|65536|linear|arithmetic|a=49; b=75; seed=62|3|11123|11133|34.30|34.30|—|4.3795|

Лучшие альтернативы блока 24 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=49; b=75; seed=62|3|11123|11133|yes|
|linear|arithmetic|a=130; b=66; seed=62|3|11797|11807|no|
|linear|arithmetic|a=2; b=194; seed=62|3|11797|11807|no|

|25|1638400|65536|linear|arithmetic|a=49; b=75; seed=57|3|27297|27308|18.92|18.92|—|6.5459|

Лучшие альтернативы блока 25 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=69; seed=57|3|27297|27308|no|
|linear|arithmetic|a=49; b=75; seed=57|3|27297|27308|yes|
|ranks|arithmetic|—|0|28514|28522|no|

|26|1703936|65536|linear|arithmetic|a=1; b=254; seed=82|3|36645|36656|6.96|6.96|—|6.0105|

Лучшие альтернативы блока 26 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=126; seed=82|3|36645|36656|no|
|linear|arithmetic|a=1; b=254; seed=82|3|36645|36656|yes|
|linear|arithmetic|a=2; b=183; seed=82|3|39316|39327|no|

|27|1769472|42102|linear|arithmetic|a=1; b=6; seed=93|3|22720|22731|6.85|6.85|—|5.9292|

Лучшие альтернативы блока 27 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=129; b=134; seed=93|3|22720|22731|no|
|linear|arithmetic|a=1; b=6; seed=93|3|22720|22731|yes|
|linear|arithmetic|a=2; b=183; seed=93|3|24329|24340|no|
