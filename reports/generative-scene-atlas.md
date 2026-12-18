# SferaPi formula atlas

Сформирован: 2026-12-18T22:15:20.610550422Z

Размеры включают параметры, остаток и 28-байтовый SPAR-контейнер. Hit — точное геометрическое/числовое предсказание; zero — нулевой MTF-ранг или нулевой остаток. H0(residual) — эмпирическая энтропия гистограммы, а не фактический размер арифметического потока.

| Файл | Исходник | Map | Блоки | Formula archive | Параметры | Остаток | Семейства |
|---|---:|---:|---:|---:|---:|---:|---|
|noise.bmp|388854|0|1|3291|49|3206|scene|

## noise.bmp

![Formula atlas for noise.bmp](generative-scene-atlas-images/noise.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|388854|scene|contextual|indexBytes=48; size=480x270; seed=20261216; noiseSpan=141; objects=rectangle,ellipse,line|49|3206|3262|99.33|99.33|—|0.1042|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|scene|contextual|indexBytes=48; size=480x270; seed=20261216; noiseSpan=141; objects=rectangle,ellipse,line|49|3206|3262|yes|
|ar2|arithmetic|a1=5972; a2=1631; b=1071563; seeds=66,77|10|330614|330632|no|
|linear|arithmetic|a=11; b=28; seed=66|3|333866|333877|no|

|scene.bmp|388854|0|1|3180|49|3095|scene|

## scene.bmp

![Formula atlas for scene.bmp](generative-scene-atlas-images/scene.bmp.png)

### Выбранные блоки

| # | Offset | Bytes | Family | Residual | Parameters | Param B | Residual B | Total B | Hit % | Zero % | Mean rank | H0 B/byte |
|---:|---:|---:|---|---|---|---:|---:|---:|---:|---:|---:|---:|
|0|0|388854|scene|contextual|indexBytes=48; size=480x270; seed=20261215; noiseSpan=7; objects=rectangle,ellipse,line|49|3095|3151|99.33|99.33|—|0.1028|

Лучшие альтернативы блока 0 (полный CSV содержит всех кандидатов):

| Family | Residual | Parameters | Param B | Residual B | Total B | Selected |
|---|---|---|---:|---:|---:|---|
|scene|contextual|indexBytes=48; size=480x270; seed=20261215; noiseSpan=7; objects=rectangle,ellipse,line|49|3095|3151|yes|
|ranks|arithmetic|—|0|260932|260940|no|
|ar2|arithmetic|a1=2705; a2=2586; b=1349097; seeds=66,77|10|282777|282795|no|
