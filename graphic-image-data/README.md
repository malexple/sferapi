# Скриншоты, логотипы и геометрическая графика

Отдельный corpus для проверки автоматических formula-кодеков на плоских цветах, тексте, антиалиасинге, геометрических объектах и интерфейсах. Он не входит ни в основной `benchmark-data`, ни в фотографический `real-image-data`.

Все изображения хранятся как несжатые 24-bit BMP. Общие `sphere-formula` и AUTO не используют known-generator family 12. Синтетические генераторы не передают codec seed, координаты или параметры: входом является только готовый BMP.

## Внешние скриншоты

Исходные PNG взяты из репозиториев открытых приложений и зафиксированы по commit hash. Для ограничения времени эксперимента изображения шире 960 пикселей пропорционально уменьшаются Pillow/LANCZOS, затем конвертируются в RGB BMP. Если результат превышает 2 000 000 байт — предел текущего scene-discovery — выполняется второе пропорциональное уменьшение, чтобы ни один скриншот не пропускал генеративный fit из-за размера.

- `external/screenshots/marktext.bmp` — скриншот MarkText, `docs/assets/marktext.png`; источник: https://github.com/marktext/marktext/tree/b35418715b83cc1f83b66014a1d12c52886966fb ; проект распространяется под MIT;
- `external/screenshots/zettlr.bmp` — скриншот Zettlr, `resources/screenshots/zettlr_view.png`; источник: https://github.com/Zettlr/Zettlr/tree/0d6f36fccba5e75342b89dbde712177e6186fc91 ; проект распространяется под GPL-3.0;
- `external/screenshots/qownnotes.bmp` — скриншот QOwnNotes, `screenshots/screenshot.png`; источник: https://github.com/QOwnNotes/QOwnNotes/tree/a4a0acaabe2ed8ee482c63988aacfa1920277928 ; проект распространяется под GPL-2.0, в каталоге `screenshots` нет отдельной лицензии.

## Внешние логотипы

`external/logos/github.bmp`, `python.bmp` и `docker.bmp` — монохромные SVG Simple Icons, растеризованные CairoSVG в 420×420 и размещённые на однотонном холсте 512×512.

- источник SVG: https://github.com/simple-icons/simple-icons/tree/f2d2ed1f1615f6a07958b923cad9454c6961e352/icons ;
- лицензия набора: CC0-1.0, https://github.com/simple-icons/simple-icons/blob/f2d2ed1f1615f6a07958b923cad9454c6961e352/LICENSE.md ;
- названия и логотипы могут быть товарными знаками владельцев; CC0 не отменяет права на товарные знаки.

Это настоящие внешние векторные контуры с антиалиасингом, а не нарисованные codec примитивы. Холст и размер растеризации выбраны для corpus.

## Синтетические контроли

- `synthetic/geometry-flat.bmp` — однотонный фон, прямоугольник, эллипсы и треугольник без антиалиасинга;
- `synthetic/geometry-grid.bmp` — повторяющаяся сетка рамок, эллипсов и линий; проверяет предел числа обнаруживаемых фигур;
- `synthetic/gradient-geometry.bmp` — плавный числовой фон с гармониками и двумя объектами;
- `synthetic/ui-dashboard.bmp` — интерфейсная сцена с панелями, кнопками, диаграммой и текстом.

Эти файлы являются synthetic/procedural controls. Их нельзя использовать как доказательство сжатия произвольных скриншотов, даже если автоматическая формула даст экстремальный результат.

## Воспроизведение

```bash
python3 scripts/export_graphic_images.py
```

Скрипт требует Python 3, Pillow 10.1+, CairoSVG и сетевой доступ к pinned raw-источникам. `manifest.csv` содержит размеры и SHA-256 всех десяти BMP. Готовые BMP включены в репозиторий, поэтому для benchmark сам экспорт запускать не нужно.

## Общий benchmark

```bash
java -jar cli/build/libs/cli-0.8.0.jar report graphic-image-data reports/graphic-image-corpus-report.md
```

Отчёт должен сравнивать полный архив, включая параметры, остаток и контейнер. Экстремальное сжатие отдельного синтетического файла не переносится на весь corpus и не смешивается с known-generator oracle. Анализ результатов и победившие семейства описаны в `reports/graphic-image-experiment-report.md`.
