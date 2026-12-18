# SferaPi formula atlas

Сформирован: 2026-12-18T23:13:25.079767925Z

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|damaged-anchors.bin|512|0|1|62|18|10|pi-helix|

## damaged-anchors.bin

![Formula atlas for damaged-anchors.bin](pi-helix-beam-atlas-images/damaged-anchors.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|512|pi-helix|flagged|prefix=4096; helix=4x4; path=independent; I0=11; steps=1,1,1; correctionBytes=8|18|10|33|98.83|98.83|—|0.1223|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|pi-helix|flagged|prefix=4096; helix=4x4; path=independent; I0=11; steps=1,1,1; correctionBytes=8|18|10|33|yes|
|ranks|arithmetic|—|0|513|519|no|
|linear|arithmetic|a=194; b=0; seed=0|3|515|524|no|

|independent.bin|512|0|1|44|11|0|pi-helix|

## independent.bin

![Formula atlas for independent.bin](pi-helix-beam-atlas-images/independent.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|512|pi-helix|zero|prefix=4096; helix=4x4; path=independent; I0=11; steps=1,1,1; correctionBytes=1|11|0|15|100.00|100.00|—|0.0000|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|pi-helix|zero|prefix=4096; helix=4x4; path=independent; I0=11; steps=1,1,1; correctionBytes=1|11|0|15|yes|
|ranks|arithmetic|—|0|515|521|no|
|linear|arithmetic|a=125; b=98; seed=48|3|514|523|no|

|linear.bin|128|0|1|42|9|0|pi-helix|

## linear.bin

![Formula atlas for linear.bin](pi-helix-beam-atlas-images/linear.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|128|pi-helix|zero|prefix=4096; helix=4x4; path=linear; I0=17; steps=53,0,0; correctionBytes=1|9|0|13|100.00|100.00|—|0.0000|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|pi-helix|zero|prefix=4096; helix=4x4; path=linear; I0=17; steps=53,0,0; correctionBytes=1|9|0|13|yes|
|ranks|arithmetic|—|0|129|135|no|
|linear|arithmetic|a=11; b=125; seed=49|3|128|137|no|
