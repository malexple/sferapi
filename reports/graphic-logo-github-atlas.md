# SferaPi formula atlas

Сформирован: 2026-12-19T12:39:43.497815817Z

**Общий formula atlas:** generator-assisted family 12 не подгоняется и не участвует в выборе кандидатов. Для неё используется отдельный `formula-oracle-report`.

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|github.bmp|786486|0|13|12682|40|12529|period, linear, lcg8, lag|

## github.bmp

![Formula atlas for github.bmp](graphic-logo-github-atlas-images/github.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|65536|period|flagged|p=3|4|39|49|99.92|99.92|—|0.0121|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|flagged|p=3|4|39|49|yes|
|linear|contextual|a=153; b=141; seed=66|3|109|118|no|
|linear|contextual|a=86; b=251; seed=66|3|113|122|no|

|1|65536|65536|linear|arithmetic|a=153; b=141; seed=247|3|1185|1195|56.06|56.06|—|1.5839|

Лучшие альтернативы блока 1 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=247|3|1185|1195|no|
|linear|arithmetic|a=153; b=141; seed=247|3|1185|1195|yes|
|linear|arithmetic|a=210; b=0; seed=247|3|1205|1215|no|

|2|131072|65536|lcg8|arithmetic|a=1; b=0; seed=0|3|1435|1445|29.91|29.91|—|2.1300|

Лучшие альтернативы блока 2 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|arithmetic|a=1; b=0; seed=0|3|1435|1445|yes|
|linear|arithmetic|a=115; b=0; seed=0|3|1435|1445|no|
|linear|arithmetic|a=153; b=141; seed=0|3|1435|1445|no|

|3|196608|65536|linear|arithmetic|a=115; b=0; seed=250|3|1834|1844|62.42|62.42|—|1.6419|

Лучшие альтернативы блока 3 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=250|3|1834|1844|yes|
|linear|arithmetic|a=129; b=0; seed=250|3|1834|1844|no|
|linear|arithmetic|a=1; b=0; seed=250|3|1834|1844|no|

|4|262144|65536|linear|arithmetic|a=115; b=0; seed=247|3|1212|1222|56.09|56.09|—|1.6152|

Лучшие альтернативы блока 4 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=247|3|1212|1222|yes|
|linear|arithmetic|a=153; b=141; seed=247|3|1212|1222|no|
|linear|arithmetic|a=210; b=0; seed=247|3|1224|1234|no|

|5|327680|65536|linear|arithmetic|a=115; b=0; seed=245|3|1034|1044|52.88|52.88|—|1.6155|

Лучшие альтернативы блока 5 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=245|3|1034|1044|yes|
|linear|arithmetic|a=153; b=141; seed=245|3|1034|1044|no|
|linear|arithmetic|a=210; b=0; seed=245|3|1038|1048|no|

|6|393216|65536|linear|arithmetic|a=115; b=0; seed=250|3|1050|1060|52.49|52.49|—|1.6226|

Лучшие альтернативы блока 6 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=250|3|1050|1060|yes|
|linear|arithmetic|a=153; b=141; seed=250|3|1050|1060|no|
|linear|arithmetic|a=210; b=0; seed=250|3|1053|1063|no|

|7|458752|65536|linear|arithmetic|a=115; b=0; seed=247|3|1145|1155|53.72|53.72|—|1.6301|

Лучшие альтернативы блока 7 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=247|3|1145|1155|yes|
|linear|arithmetic|a=153; b=141; seed=247|3|1145|1155|no|
|linear|arithmetic|a=210; b=0; seed=247|3|1148|1158|no|

|8|524288|65536|linear|arithmetic|a=115; b=0; seed=245|3|1717|1727|63.11|63.11|—|1.6118|

Лучшие альтернативы блока 8 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=245|3|1717|1727|yes|
|linear|arithmetic|a=1; b=0; seed=245|3|1717|1727|no|
|linear|arithmetic|a=210; b=0; seed=245|3|1735|1745|no|

|9|589824|65536|linear|arithmetic|a=115; b=0; seed=250|3|846|856|69.53|69.53|—|1.3104|

Лучшие альтернативы блока 9 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=115; b=0; seed=250|3|846|856|yes|
|linear|arithmetic|a=1; b=0; seed=250|3|846|856|no|
|linear|arithmetic|a=210; b=0; seed=250|3|852|862|no|

|10|655360|65536|lcg8|arithmetic|a=1; b=0; seed=0|3|1032|1042|23.69|23.69|—|2.0986|

Лучшие альтернативы блока 10 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lcg8|arithmetic|a=1; b=0; seed=0|3|1032|1042|yes|
|linear|arithmetic|a=115; b=0; seed=0|3|1032|1042|no|
|linear|arithmetic|a=153; b=141; seed=0|3|1032|1042|no|

|11|720896|65536|lag|zero|lag=1026|2|0|7|100.00|100.00|—|0.0000|

Лучшие альтернативы блока 11 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|lag|zero|lag=1026|2|0|7|yes|
|period|zero|p=3|4|0|9|no|
|linear|flagged|a=153; b=141; seed=245|3|71|80|no|

|12|786432|54|period|zero|p=3|4|0|7|100.00|100.00|—|0.0000|

Лучшие альтернативы блока 12 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|period|zero|p=3|4|0|7|yes|
|linear|flagged|a=153; b=141; seed=250|3|8|15|no|
|linear|flagged|a=86; b=251; seed=250|3|8|15|no|
