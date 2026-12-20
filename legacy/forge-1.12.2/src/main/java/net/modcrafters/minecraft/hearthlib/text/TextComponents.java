package net.modcrafters.minecraft.hearthlib.text;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;

// Core's Text as a 1.12.2 chat component.
public final class TextComponents {
    private TextComponents() {
    }

    public static ITextComponent of(Text text) {
        if (text instanceof Text.Key) {
            Text.Key key = (Text.Key) text;
            Object[] args = new Object[key.args().size()];
            for (int index = 0; index < args.length; index++) {
                Object argument = key.args().get(index);
                args[index] = argument instanceof Text ? of((Text) argument) : argument;
            }
            return new TextComponentTranslation(key.key(), args);
        }
        if (text instanceof Text.Plain) {
            return new TextComponentString(((Text.Plain) text).value());
        }
        if (text instanceof Text.Join) {
            Text.Join join = (Text.Join) text;
            ITextComponent joined = new TextComponentString("");
            for (int index = 0; index < join.parts().size(); index++) {
                if (index > 0) {
                    joined.appendText(join.separator());
                }
                joined.appendSibling(of(join.parts().get(index)));
            }
            return joined;
        }
        throw new IllegalArgumentException("Unknown text " + text);
    }
}
