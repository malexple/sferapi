# Тестовый корпус SferaPi

Корпус содержит 24 файла: 17 исходных и 7 процедурных. Он предназначен не для демонстрации заранее желаемого результата, а для выявления сильных и слабых сторон кодека.

Основной `report` и AUTO не используют generator-assisted family 12. Процедурные `images/scene.bmp` и `images/noise.bmp` остаются в общем corpus как обычные входные байты, но их known-generator результаты 3180/3291 байта измеряются только отдельным `sphere-formula-oracle`/`formula-oracle-report` и не входят в общий headline. Исторический oracle-inclusive замер сохранён в `reports/corpus-report-oracle-inclusive-historical.md` с явной маркировкой.

## Группы

- `text/natural-en.txt` — естественный английский текст, Pride and Prejudice, Project Gutenberg, https://www.gutenberg.org/cache/epub/1342/pg1342.txt;
- `text/russian-synthetic.txt` — синтетический русский UTF-8 с варьирующимися номерами и значениями;
- `text/source-code.txt` — исходники и конфигурация проекта;
- `structured/events.jsonl` — типовые события с повторяющимися ключами;
- `structured/measurements.csv` — временные ряды;
- `structured/telemetry.sqlite` — настоящая SQLite БД с таблицами и индексом;
- `mixed` — смешанные записи и почти нулевой массив;
- `random` — детерминированный непредсказуемый контроль;
- `images/*.bmp` — сырые изображения;
- `images/*.png`, `scene.jpg` — уже сжатые изображения;
- `video/moving-160x120-32f.yuv` — 32 кадра raw YUV420p, 160×120, 15 fps;
- `video/moving-h264.mp4` — уже сжатое H.264 видео;
- `video/moving-ffv1.mkv` — видео, сжатое FFV1 без потерь;
- `procedural/lcg16-1m.bin` — 1 МиБ пар big-endian из LCG modulo 65536;
- `procedural/ar2-recurrence.bin` — точная Q14-рекуррентность `x[n]=(0,75·x[n−1]+0,125·x[n−2]+b) mod 256`;
- `procedural/ar2-noise.bin` — 262 144 байта стационарного процесса `x[n]=128+1,6·(x[n−1]−128)−0,8·(x[n−2]−128)+e`, где `e` равномерно выбирается из `−3…3`, с округлением и ограничением диапазона `0…255`; seed `20261218`, генератор `scripts/generate_ar2_noise.py`;
- `procedural/sine-noise.bin` — квантованный синус с небольшим шумом;
- `procedural/period-noise.bin` — период 37 байт с редкими поправками;
- `procedural/sphere-orbit.bin` — fixed-point вращение со снапом к вершинам и 3 % случайных поправок;
- `procedural/random-256k.bin` — независимый случайный контроль fallback.

`manifest.csv` содержит размеры и SHA-256 файлов. Эталоном качества для lossless-кодеков является точное побайтовое восстановление. На уже сжатых PNG/JPEG/MP4/MKV рост размера является нормальным результатом, а не ошибкой распаковки.

## Запуск

```bash
java -jar cli/build/libs/cli-0.8.0.jar bench benchmark-data/text/natural-en.txt
java -jar cli/build/libs/cli-0.8.0.jar report benchmark-data reports/corpus-report.md
```

Если 7-Zip не находится автоматически:

```bash
# Linux/macOS
SFERAPI_7ZIP=/path/to/7zz java -jar cli/build/libs/cli-0.8.0.jar report benchmark-data reports/corpus-report.md

# Windows PowerShell
$env:SFERAPI_7ZIP='C:\Program Files\7-Zip\7z.exe'
java -jar cli/build/libs/cli-0.8.0.jar report benchmark-data reports/corpus-report.md
```

Файлы уже включены в дистрибутив. Для их пересоздания используется `tools/generate_corpus.py`; генератору нужны Python 3, Pillow и опционально FFmpeg.
