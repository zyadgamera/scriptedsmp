package vexbot.client;

public final class SettingsLayout {
   public static final int W = 420;
   public static final int H = 250;
   public static final int SIDE_W = 100;
   public static final int CONT_X = 100;
   public static final int TITLE_X = 14;
   public static final int TITLE_Y = 14;
   public static final int SEARCH_X0 = 10;
   public static final int SEARCH_Y0 = 32;
   public static final int SEARCH_X1 = 90;
   public static final int SEARCH_Y1 = 48;
   public static final int SEARCH_TEXT_MAX = 70;
   public static final int SEARCH_TEXT_X = 16;
   public static final int SEARCH_TEXT_Y = 36;
   public static final int SECTION_Y0 = 60;
   public static final int SECTION_GAP = 10;
   public static final int SIDE_ROW_H = 18;
   public static final int SIDE_TEXT_X = 16;
   public static final int SIDE_COUNT_RIGHT = 92;
   public static final int SIDE_LABEL_MAX = 58;
   public static final int HEAD_NAME_X = 114;
   public static final int HEAD_NAME_Y = 14;
   public static final int HEAD_DESC_X = 114;
   public static final int HEAD_DESC_Y = 32;
   public static final int HEAD_DESC_MAX = 286;
   public static final int BTN_RESET_X0 = 366;
   public static final int BTN_RESET_X1 = 406;
   public static final int BTN_TEAM_X0 = 302;
   public static final int BTN_TEAM_X1 = 362;
   public static final int BTN_Y0 = 10;
   public static final int BTN_Y1 = 26;
   public static final int HEAD_RULE_Y = 48;
   public static final int PANE_LABEL_X = 114;
   public static final int PANE_LABEL_Y = 56;
   public static final int LIST_Y0 = 68;
   public static final int LIST_Y1 = 228;
   public static final int ROW_H = 26;
   public static final int ROW_NAME_X = 114;
   public static final int ROW_NAME_DY = 4;
   public static final int ROW_DESC_DY = 14;
   public static final int ROW_DESC_MAX = 226;
   public static final int CTRL_RIGHT = 404;
   public static final int PILL_W = 26;
   public static final int PILL_H = 12;
   public static final int CTRL_W = 56;
   public static final int CTRL_H = 14;
   public static final int SCROLL_X = 413;
   public static final int FOOTER_Y = 236;
   public static final int C_BACKDROP = -1778384896;
   public static final int C_CARD = -15526368;
   public static final int C_SIDE = -15855337;
   public static final int C_EDGE = -14406856;
   public static final int C_ROW_ALT = -15197147;
   public static final int C_SEL = -14932426;
   public static final int C_SEL_BAR = -11886849;
   public static final int C_TEXT = -1446412;
   public static final int C_DIM = -7695194;
   public static final int C_FAINT = -10721672;
   public static final int C_CHIP = -14736079;
   public static final int C_CHIP_TEXT = -8747880;
   public static final int C_ACCENT = -670639;
   public static final int C_BADGE = -13883884;
   public static final int C_ON = -13664272;
   public static final int C_OFF = -13025202;
   public static final int C_KNOB = -1;
   public static final int C_KNOB_OFF = -6906452;
   public static final int C_SCROLL_BG = -15065303;
   public static final int C_SCROLL = -13353908;
   public static final int C_FIELD = -16118767;

   private SettingsLayout() {
   }

   public static int rowsVisible() {
      return 6;
   }

   public static int sectionY(int[] entriesPerSection, int index) {
      int y = 60;

      for (int i = 0; i < index; i++) {
         y += 12 + Math.max(1, entriesPerSection[i]) * 18 + 10;
      }

      return y;
   }

   public static int entryY(int sectionY, int i) {
      return sectionY + 12 + i * 18;
   }
}
