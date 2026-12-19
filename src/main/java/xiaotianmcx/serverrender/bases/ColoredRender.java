package xiaotianmcx.serverrender.bases;

import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import xiaotianmcx.serverrender.ServerRender;

@SuppressWarnings("unused")
public interface ColoredRender extends ServerRender {
    ColorRGBA getColor();

    void setColor(ColorRGBA color);

    /**
     * Maps an ARGB color to the nearest concrete block, and derives a brightness override.
     *
     * @author XiaotianMCX
     */
    final class ColorToBlock {
        //#if MC < 260200
        private static final BlockState[] CONCRETE = {
                Blocks.WHITE_CONCRETE.defaultBlockState(),
                Blocks.ORANGE_CONCRETE.defaultBlockState(),
                Blocks.MAGENTA_CONCRETE.defaultBlockState(),
                Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(),
                Blocks.YELLOW_CONCRETE.defaultBlockState(),
                Blocks.LIME_CONCRETE.defaultBlockState(),
                Blocks.PINK_CONCRETE.defaultBlockState(),
                Blocks.GRAY_CONCRETE.defaultBlockState(),
                Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(),
                Blocks.CYAN_CONCRETE.defaultBlockState(),
                Blocks.PURPLE_CONCRETE.defaultBlockState(),
                Blocks.BLUE_CONCRETE.defaultBlockState(),
                Blocks.BROWN_CONCRETE.defaultBlockState(),
                Blocks.GREEN_CONCRETE.defaultBlockState(),
                Blocks.RED_CONCRETE.defaultBlockState(),
                Blocks.BLACK_CONCRETE.defaultBlockState()
        };
        //#else
        //$$ private static final BlockState[] CONCRETE = (BlockState[]) Blocks.CONCRETE.asList().toArray();
        //#endif

        /** Same order as CONCRETE. */
        private static final int[] DYE_RGB = {
                0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
                0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21
        };

        private ColorToBlock() {
        }

        /**
         * Returns the concrete block state closest to the given ARGB colour.
         *
         * @param argb the colour in 0xAARRGGBB form
         * @return the nearest concrete block state
         */
        public static BlockState nearestBlock(int argb) {
            return CONCRETE[nearestIndex(argb)];
        }

        /**
         * Returns the index of the nearest dye colour (0 = white, 15 = black).
         *
         * @param argb the colour in 0xAARRGGBB form
         * @return the dye index
         */
        static int nearestIndex(int argb) {
            int r = (argb >> 16) & 0xFF;
            int g = (argb >> 8) & 0xFF;
            int b = argb & 0xFF;
            int best = 0;
            int bestD = Integer.MAX_VALUE;
            for (int i = 0; i < DYE_RGB.length; i++) {
                int dr = r - ((DYE_RGB[i] >> 16) & 0xFF);
                int dg = g - ((DYE_RGB[i] >> 8) & 0xFF);
                int db = b - (DYE_RGB[i] & 0xFF);
                int d = dr * dr + dg * dg + db * db;
                if (d < bestD) {
                    bestD = d;
                    best = i;
                }
            }
            return best;
        }

        /**
         * Packs a brightness override from the colour luminance.
         * Bright colours get a higher sky/block light value so wireframes stay visible in the dark.
         *
         * @param argb  the colour in 0xAARRGGBB form
         * @param index the dye index returned by {@link #nearestIndex(int)}
         * @return the packed brightness override (block in bits 0-3, sky in bits 4-7)
         */
        static int brightness(int argb, int index) {
            int r = (argb >> 16) & 0xFF;
            int g = (argb >> 8) & 0xFF;
            int b = argb & 0xFF;
            int lum = (r * 299 + g * 587 + b * 114) / 1000;
            int base = 4 + (lum * 11) / 255;
            int dyeLum = ((DYE_RGB[index] >> 16 & 0xFF) * 299
                    + (DYE_RGB[index] >> 8 & 0xFF) * 587
                    + (DYE_RGB[index] & 0xFF) * 114) / 1000;
            if (dyeLum < 80) base += 3;
            base = Math.min(base, 15);
            return base | (base << 4);
        }
    }
}
