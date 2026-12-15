package com.uxplima.shop.adapter.inbound;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

import org.bukkit.command.CommandSender;

import com.uxplima.shop.adapter.outbound.config.MoneyText;
import com.uxplima.shop.application.SellItems;
import com.uxplima.shop.application.message.Keys;
import com.uxplima.shop.domain.CurrencyId;
import com.uxplima.shop.domain.Money;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.message.Messages;

public final class SellReceipt {

    private final Messages messages;
    private final Supplier<MoneyText> money;

    public SellReceipt(Messages messages, Supplier<MoneyText> money) {
        this.messages = Objects.requireNonNull(messages, "messages");
        this.money = Objects.requireNonNull(money, "money");
    }

    public void say(CommandSender who, SellItems.Result result) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(result, "result");
        if (result.isEmpty()) {
            messages.send(who, Keys.SELL_NOTHING);
            return;
        }
        for (Map.Entry<CurrencyId, Money> total : result.totals().entrySet()) {
            messages.send(
                    who,
                    Keys.SELL_DONE,
                    Text.placeholder("amount", Integer.toString(result.items())),
                    Text.placeholder(
                            "price", money.get().of(total.getValue(), line -> messages.expandLine(who, line))));
        }
        List<?> refused = result.refused();
        if (!refused.isEmpty()) {
            messages.send(who, Keys.SELL_REFUSED, Text.placeholder("amount", Integer.toString(refused.size())));
        }
    }
}
