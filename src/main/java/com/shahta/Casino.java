package com.shahta;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/** Казино только на игровые доллары. В среднем казино всегда в плюсе, как настоящее. */
public final class Casino {
    private Casino() {}

    public static final int[] BETS = {10, 100, 500, 1000, 5000, 10000};

    public static void play(ServerPlayer player, ShahtaData.Profile profile, String arg) {
        String[] parts = arg.split(":");
        if (parts.length != 2) return;
        int bet = 0;
        for (int b : BETS) {
            if (parts[1].equals(String.valueOf(b))) bet = b;
        }
        if (bet == 0) return;
        if (profile.money < bet) {
            Shop.say(player, "Не хватает денег на ставку");
            return;
        }
        RandomSource random = player.getRandom();
        long win;
        if (parts[0].equals("slots")) {
            int a = random.nextInt(5), b = random.nextInt(5), c = random.nextInt(5);
            profile.reels = new int[]{a, b, c};
            if (a == b && b == c) win = bet * (a == 4 ? 25L : 8L);   // 4 = алмаз, джекпот
            else if (a == b || b == c || a == c) win = bet;          // пара: ставка возвращается
            else win = 0;
        } else if (parts[0].equals("coin")) {
            win = random.nextInt(100) < 47 ? bet * 2L : 0;           // шанс 47%
            profile.reels = new int[]{win > 0 ? 1 : 0};              // 1 = орёл, 0 = решка
        } else {
            return;
        }
        profile.money += win - bet;
        profile.spin++;
        if (win > bet) profile.casinoText = "§aВыигрыш: " + win + " $";
        else if (win == bet) profile.casinoText = "§eСтавка вернулась";
        else profile.casinoText = "§cПроигрыш: " + bet + " $";
        if (parts[0].equals("coin")) {
            profile.casinoText = (win > 0 ? "§aОрёл! " : "§cРешка. ") + profile.casinoText;
        }
    }
}
