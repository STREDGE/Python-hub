package ru.tihoryadom;

import java.util.Random;

/** Match acknowledgement to the action, without implying an improvement in mood. */
final class Praise {
    private static final String[] CARE = {
        "Ты молодец, что уделяешь себе время.",
        "Здорово, что ты находишь минутку для себя.",
        "Как бережно ты сейчас относишься к себе.",
        "Здорово, что ты прислушиваешься к себе.",
        "Ты молодец. Спасибо тебе за эту минуту заботы о себе."
    };
    private static final String[] FOUND = {
        "Как здорово у тебя получилось!",
        "Ты молодец! Получилось!",
        "Отлично! Как точно ты всё замечаешь.",
        "Здорово! У тебя получилось.",
        "Вот это внимание к деталям!"
    };
    private final Random random = new Random();
    private int care = -1, found = -1;

    private int another(int length, int previous) {
        if (previous < 0) return random.nextInt(length);
        return (previous+1+random.nextInt(length-1)) % length;
    }

    String care() { care=another(CARE.length,care); return CARE[care]; }
    String found() { found=another(FOUND.length,found); return FOUND[found]; }
}
