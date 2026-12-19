# Реальные изображения для scene-discovery

Отдельный corpus для автоматического поиска генеративных моделей. Файлы не входят в основной `benchmark-data`, чтобы не смешивать итоги прежних экспериментов с новым направлением. Свежий общий замер без generator-assisted family 12 находится в `reports/real-image-corpus-report.md`; AUTO составляет 546 071 / 152 610 / 527 093 байта для astronaut / camera / coffee соответственно.

- `astronaut.bmp` — RGB-фотография Eileen Collins, 512×512; источник `skimage.data.astronaut`, NASA Great Images, public domain;
- `coffee.bmp` — RGB-фотография чашки кофе, 600×400; источник `skimage.data.coffee`, CC0, Rachel Michetti;
- `camera.bmp` — grayscale-фотография, преобразованная в RGB без изменения значений каналов, 512×512; источник `skimage.data.camera`, CC0, Lav Varshney.

Описания и лицензии: https://scikit-image.org/docs/stable/api/skimage.data.html

Исходные массивы получены из `scikit-image 0.25.2` и сохранены Pillow как несжатые 24-bit BMP. Это не процедурные изображения и не кропы синтетической сцены. Размеры и SHA-256 находятся в `manifest.csv`.

Для воспроизведения BMP используется `scripts/export_real_images.py`; ему нужны Python, Pillow и scikit-image.
