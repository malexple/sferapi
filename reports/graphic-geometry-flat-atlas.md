# SferaPi formula atlas

Сформирован: 2026-12-19T12:38:44.734338074Z

**Общий formula atlas:** generator-assisted family 12 не подгоняется и не участвует в выборе кандидатов. Для неё используется отдельный `formula-oracle-report`.

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|geometry-flat.bmp|460854|0|8|3694|30|3582|linear, orbit-global, period|

## geometry-flat.bmp

![Formula atlas for geometry-flat.bmp](graphic-geometry-flat-atlas-images/geometry-flat.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|linear|arithmetic|a=83; b=203; seed=66|3|497|507|59.29|59.29|—|1.6049|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=33; b=221; seed=66|3|497|507|no|
|linear|arithmetic|a=36; b=125; seed=66|3|497|507|no|
|linear|arithmetic|a=83; b=203; seed=66|3|497|507|yes|

|1|65536|65536|linear|arithmetic|a=83; b=203; seed=241|3|598|608|57.93|57.93|—|1.6740|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=33; b=221; seed=241|3|598|608|no|
|linear|arithmetic|a=36; b=125; seed=241|3|598|608|no|
|linear|arithmetic|a=83; b=203; seed=241|3|598|608|yes|

|2|131072|65536|linear|arithmetic|a=83; b=203; seed=238|3|440|450|64.06|64.06|—|1.2078|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=161; b=220; seed=238|3|440|450|no|
|linear|arithmetic|a=83; b=203; seed=238|3|440|450|yes|
|orbit-shared|arithmetic|q=[15136, 27257, -1309, 9996]; angle=124.977°; axis=[0.938,-0.045,0.344]|8|458|473|no|

|3|196608|65536|linear|arithmetic|a=83; b=203; seed=245|3|581|591|46.27|46.27|—|2.2549|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=11; b=187; seed=245|3|581|591|no|
|linear|arithmetic|a=83; b=203; seed=245|3|581|591|yes|
|ar2|arithmetic|a1=7519; a2=6508; b=466829; seeds=245,241|9|623|639|no|

|4|262144|65536|linear|arithmetic|a=83; b=203; seed=241|3|602|612|43.04|43.04|—|2.2511|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=11; b=187; seed=241|3|602|612|no|
|linear|arithmetic|a=19; b=11; seed=241|3|602|612|no|
|linear|arithmetic|a=83; b=203; seed=241|3|602|612|yes|

|5|327680|65536|linear|arithmetic|a=83; b=203; seed=238|3|608|618|48.18|48.18|—|2.1236|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=83; b=203; seed=238|3|608|618|yes|
|ar2|arithmetic|a1=7689; a2=6642; b=413660; seeds=238,245|9|653|669|no|
|ar2|arithmetic|a1=25830; a2=-16384; b=1408503; seeds=238,245|10|653|670|no|

|6|393216|65536|orbit-global|arithmetic|q=[15149, 27203, -1494, 10096]; angle=124.925°; axis=[0.936,-0.051,0.347]|8|256|271|0.00|99.95|0.022|0.0080|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|orbit-global|arithmetic|q=[15149, 27203, -1494, 10096]; angle=124.925°; axis=[0.936,-0.051,0.347]|8|256|271|yes|
|orbit-global|arithmetic|q=[15149, 27203, -2006, 10096]; angle=124.975°; axis=[0.935,-0.069,0.347]|8|256|271|no|
|orbit-shared|arithmetic|q=[15149, 27203, -1494, 10096]; angle=124.925°; axis=[0.936,-0.051,0.347]|8|304|319|no|

|7|458752|2102|period|zero|p=3|4|0|8|100.00|100.00|—|0.0000|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|zero|p=3|4|0|8|yes|
|linear|flagged|a=36; b=125; seed=241|3|26|34|no|
|linear|flagged|a=83; b=203; seed=241|3|26|34|no|
