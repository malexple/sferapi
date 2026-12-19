# SferaPi formula atlas

Сформирован: 2026-12-19T12:39:05.976073689Z

**Общий formula atlas:** generator-assisted family 12 не подгоняется и не участвует в выборе кандидатов. Для неё используется отдельный `formula-oracle-report`.

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|ui-dashboard.bmp|768054|0|12|24237|42|24082|orbit-global, linear, lcg8, period|

## ui-dashboard.bmp

![Formula atlas for ui-dashboard.bmp](graphic-ui-dashboard-atlas-images/ui-dashboard.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|orbit-global|arithmetic|q=[13464, 16922, 14110, 20173]; angle=131.477°; axis=[0.566,0.472,0.675]|8|458|473|0.00|99.72|0.071|0.0330|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|orbit-global|arithmetic|q=[13464, 16922, 14110, 19149]; angle=130.479°; axis=[0.580,0.483,0.656]|8|458|473|no|
|orbit-global|arithmetic|q=[13464, 16922, 14110, 20173]; angle=131.477°; axis=[0.566,0.472,0.675]|8|458|473|yes|
|linear|arithmetic|a=103; b=247; seed=66|3|472|482|no|

|1|65536|65536|linear|arithmetic|a=215; b=214; seed=48|3|646|656|73.70|73.70|—|1.4955|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=123; b=122; seed=48|3|646|656|no|
|linear|arithmetic|a=133; b=132; seed=48|3|646|656|no|
|linear|arithmetic|a=215; b=214; seed=48|3|646|656|yes|

|2|131072|65536|linear|arithmetic|a=215; b=214; seed=238|3|1447|1457|70.40|70.40|—|1.8575|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=123; b=122; seed=238|3|1447|1457|no|
|linear|arithmetic|a=133; b=132; seed=238|3|1447|1457|no|
|linear|arithmetic|a=215; b=214; seed=238|3|1447|1457|yes|

|3|196608|65536|lcg8|arithmetic|a=1; b=0; seed=255|3|1536|1546|63.23|63.23|—|2.1546|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|arithmetic|a=1; b=0; seed=255|3|1536|1546|yes|
|linear|arithmetic|a=123; b=122; seed=255|3|1536|1546|no|
|linear|arithmetic|a=133; b=132; seed=255|3|1536|1546|no|

|4|262144|65536|lcg8|arithmetic|a=1; b=0; seed=255|3|1913|1923|62.52|62.52|—|2.2266|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|arithmetic|a=1; b=0; seed=255|3|1913|1923|yes|
|linear|arithmetic|a=123; b=122; seed=255|3|1913|1923|no|
|linear|arithmetic|a=133; b=132; seed=255|3|1913|1923|no|

|5|327680|65536|lcg8|arithmetic|a=1; b=0; seed=255|3|3365|3375|43.41|43.41|—|2.9528|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|arithmetic|a=1; b=0; seed=255|3|3365|3375|yes|
|linear|arithmetic|a=121; b=120; seed=255|3|3365|3375|no|
|linear|arithmetic|a=123; b=122; seed=255|3|3365|3375|no|

|6|393216|65536|linear|arithmetic|a=121; b=120; seed=246|3|2285|2295|46.89|46.89|—|2.6808|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=121; b=120; seed=246|3|2285|2295|yes|
|linear|arithmetic|a=123; b=122; seed=246|3|2285|2295|no|
|linear|arithmetic|a=215; b=214; seed=246|3|2285|2295|no|

|7|458752|65536|lcg8|arithmetic|a=1; b=0; seed=255|3|4096|4106|58.43|58.43|—|2.5570|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|arithmetic|a=1; b=0; seed=255|3|4096|4106|yes|
|linear|arithmetic|a=123; b=122; seed=255|3|4096|4106|no|
|linear|arithmetic|a=133; b=132; seed=255|3|4096|4106|no|

|8|524288|65536|linear|arithmetic|a=121; b=120; seed=200|3|862|872|42.41|42.41|—|2.5287|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=247; seed=200|3|862|872|no|
|linear|arithmetic|a=121; b=120; seed=200|3|862|872|yes|
|linear|arithmetic|a=30; b=29; seed=200|3|868|878|no|

|9|589824|65536|linear|arithmetic|a=103; b=247; seed=170|3|4421|4431|47.67|47.67|—|2.8699|

Лучшие альтернативы блока 9 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=103; b=247; seed=170|3|4421|4431|yes|
|linear|arithmetic|a=214; b=77; seed=170|3|4609|4619|no|
|linear|arithmetic|a=34; b=69; seed=170|3|4609|4619|no|

|10|655360|65536|linear|arithmetic|a=137; b=97; seed=241|3|2750|2760|50.23|50.23|—|2.5108|

Лучшие альтернативы блока 10 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=137; b=97; seed=241|3|2750|2760|yes|
|linear|arithmetic|a=245; b=73; seed=241|3|2750|2760|no|
|linear|arithmetic|a=70; b=138; seed=241|3|2838|2848|no|

|11|720896|47158|period|contextual|p=3|4|303|314|99.36|99.36|—|0.0913|

Лучшие альтернативы блока 11 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|contextual|p=3|4|303|314|yes|
|linear|contextual|a=137; b=97; seed=28|3|424|434|no|
|linear|arithmetic|a=57; b=246; seed=28|3|429|439|no|
