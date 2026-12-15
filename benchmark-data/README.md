# Тестовый корпус SferaPi

Корпус содержит 17 файлов и около 6,7 МиБ. Он предназначен не для демонстрации заранее желаемого результата, а для выявления сильных и слабых сторон кодека.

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
- `video/moving-ffv1.mkv` — видео, сжатое FFV1 без потерь.

`manifest.csv` содержит размеры и SHA-256 файлов. Эталоном качества для lossless-кодеков является точное побайтовое восстановление. На уже сжатых PNG/JPEG/MP4/MKV рост размера является нормальным результатом, а не ошибкой распаковки.

## Запуск

```bash
java -jar cli/build/libs/cli-0.3.0.jar bench benchmark-data/text/natural-en.txt
java -jar cli/build/libs/cli-0.3.0.jar report benchmark-data reports/corpus-report.md
```

Если 7-Zip не находится автоматически:

```bash
# Linux/macOS
SFERAPI_7ZIP=/path/to/7zz java -jar cli/build/libs/cli-0.3.0.jar report benchmark-data reports/corpus-report.md

# Windows PowerShell
$env:SFERAPI_7ZIP='C:\Program Files\7-Zip\7z.exe'
java -jar cli/build/libs/cli-0.3.0.jar report benchmark-data reports/corpus-report.md
```

Файлы уже включены в дистрибутив. Для их пересоздания используется `tools/generate_corpus.py`; генератору нужны Python 3, Pillow и опционально FFmpeg.
