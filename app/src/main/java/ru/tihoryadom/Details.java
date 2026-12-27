package ru.tihoryadom;

/** Coordinates are relative to the uncropped painting, independent of display zoom. */
final class Details {
    final String name, clue;
    final float x, y;
    private final float halfWidth, halfHeight;

    private Details(String name, String clue, int cx, int cy, int rx, int ry,
                    int width, int height) {
        this.name = name;
        this.clue = clue;
        x = (float) cx / width;
        y = (float) cy / height;
        // Allow a small space around the painted outline for a fingertip.
        halfWidth = (rx + 6f) / width;
        halfHeight = (ry + 6f) / height;
    }

    boolean hit(float x, float y) {
        return x >= 0 && x <= 1 && y >= 0 && y <= 1
                && Math.abs(x - this.x) <= halfWidth
                && Math.abs(y - this.y) <= halfHeight;
    }

    static final Details[][] SETS = {
        {   // Ян ван Эйк. Портрет четы Арнольфини
            new Details("круглое зеркало", "Посмотри на стену между двумя фигурами.",
                    251, 200, 38, 38, 497, 680),
            new Details("деревянные башмаки", "Взгляни на пол в левом нижнем углу.",
                    38, 614, 40, 48, 497, 680),
            new Details("зажжённую свечу", "На люстре слева мерцает маленький огонёк.",
                    208, 49, 11, 24, 497, 680),
            new Details("чётки", "Слева от зеркала свисает тонкая нить бусин.",
                    202, 193, 9, 39, 497, 680),
            new Details("красные туфельки", "Посмотри на пол у дальней стены между фигурами.",
                    254, 429, 28, 17, 497, 680)
        },
        {   // Ганс Гольбейн Младший. Послы
            new Details("лютню", "На нижней полке справа виден округлый корпус инструмента.",
                    372, 335, 64, 30, 570, 562),
            new Details("небесный глобус", "Поищи шар со звёздами слева на верхней полке.",
                    242, 135, 36, 36, 570, 562),
            new Details("земной глобус", "На нижней полке слева виден шар с картой мира.",
                    257, 337, 32, 32, 570, 562),
            new Details("медальон", "Проследи за цепью на груди мужчины слева.",
                    161, 216, 15, 16, 570, 562),
            new Details("раскрытую книгу", "Светлые страницы видны под лютней.",
                    355, 377, 37, 17, 570, 562)
        },
        {   // Питер Брейгель Старший. Охотники на снегу
            new Details("летящую птицу", "В небе справа от деревьев расправлены тёмные крылья.",
                    405, 106, 20, 12, 570, 406),
            new Details("птицу на ветке", "Присмотрись к верхним ветвям чуть правее середины картины.",
                    324, 77, 11, 11, 570, 406),
            new Details("костёр", "У дома слева виден тёплый оранжевый свет.",
                    64, 245, 21, 17, 570, 406),
            new Details("лестницу", "Посмотри на край заснеженной крыши справа внизу.",
                    495, 348, 18, 27, 570, 406),
            new Details("горную вершину", "Проследи за силуэтом гор у правого края неба.",
                    498, 90, 54, 32, 570, 406)
        }
    };
}
