# SferaPi known-generator oracle atlas

Сформирован: 2026-12-19T10:54:30.082697052Z

**Known-generator proof-of-concept: family 12 использует заранее известные seed и структуру сцены. Эти результаты не входят в общий AUTO benchmark.**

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
|scene-regions|contextual|size=480x270; regions=46; depth=3|3433|325869|329310|no|
|scene-discovery|contextual|size=480x270; shapes=3; modes=1,2,4; periods=70,35,70|201|329481|329690|no|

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
|scene-discovery|contextual|size=480x270; shapes=3; modes=2,1,3; periods=35,45,70|201|124146|124355|no|
|scene-regions-mixed|contextual|size=480x270; regions=55; depth=3; harmonicChannels=5; periodChannels=23|4278|159359|163645|no|
