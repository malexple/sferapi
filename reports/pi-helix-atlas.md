# SferaPi formula atlas

Сформирован: 2026-12-18T22:48:12.322678353Z

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|bmp-excerpt.bin|4096|0|1|3330|10|3285|ar2|

## bmp-excerpt.bin

![Formula atlas for bmp-excerpt.bin](pi-helix-atlas-images/bmp-excerpt.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|4096|ar2|arithmetic|a1=1410; a2=931; b=1931148; seeds=66,77|10|3285|3301|1.42|1.42|—|6.7431|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|ar2|arithmetic|a1=1410; a2=931; b=1931148; seeds=66,77|10|3285|3301|yes|
|period|arithmetic|p=3|4|3337|3347|no|
|linear|contextual|a=0; b=166; seed=66|3|3422|3431|no|

|pi-helix-independent.bin|512|0|1|44|11|0|pi-helix|

## pi-helix-independent.bin

![Formula atlas for pi-helix-independent.bin](pi-helix-atlas-images/pi-helix-independent.bin.png)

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

|pi-helix-linear.bin|128|0|1|42|9|0|pi-helix|

## pi-helix-linear.bin

![Formula atlas for pi-helix-linear.bin](pi-helix-atlas-images/pi-helix-linear.bin.png)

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

|text-excerpt.bin|88|0|1|100|3|64|linear|

## text-excerpt.bin

![Formula atlas for text-excerpt.bin](pi-helix-atlas-images/text-excerpt.bin.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|88|linear|arithmetic|a=0; b=32; seed=65|3|64|71|13.79|13.79|—|4.0595|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|linear|arithmetic|a=0; b=32; seed=65|3|64|71|yes|
|linear|arithmetic|a=128; b=160; seed=65|3|70|77|no|
|linear|arithmetic|a=64; b=46; seed=65|3|74|81|no|
