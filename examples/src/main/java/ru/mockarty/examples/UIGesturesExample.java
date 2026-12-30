package ru.mockarty.examples;

import ru.mockarty.builder.UITestBuilder;

/** Print an Android recording. Replace the package with one on the device. */
public final class UIGesturesExample {
    public static void main(String[] args) {
        UITestBuilder ui = UITestBuilder.named("Read next article").platform("android").appId("org.example.reader")
                .swipe(540, 1800, 540, 600, 350).scroll("down");
        System.out.println(ui.toJson());
    }
}
