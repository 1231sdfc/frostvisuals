package dev.frostvisuals.modules.hud;

import dev.frostvisuals.core.BooleanSetting;
import dev.frostvisuals.core.ThemeManager;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public class KeystrokesModule extends HudModule {
   private final BooleanSetting showMouse = this.addSetting(new BooleanSetting("Show Mouse", true));
   private final BooleanSetting showSpace = this.addSetting(new BooleanSetting("Show Space", true));
   private final BooleanSetting showModifiers = this.addSetting(new BooleanSetting("Show Shift / Ctrl", false));
   private final BooleanSetting showCps = this.addSetting(new BooleanSetting("Show CPS", true));
   private final BooleanSetting accentHighlight = this.addSetting(new BooleanSetting("Accent Highlight", true));
   private static final int CLICK_BUF_SIZE = 64;
   private static final int CLICK_BUF_MASK = CLICK_BUF_SIZE - 1;
   private static final String[] CPS_LABELS = new String[100];
   static {
      for (int i = 0; i < 100; i++) {
         CPS_LABELS[i] = i + " CPS";
      }
   }
   private final long[] leftClicks = new long[CLICK_BUF_SIZE];
   private int leftHead = 0;
   private int leftTail = 0;
   private final long[] rightClicks = new long[CLICK_BUF_SIZE];
   private int rightHead = 0;
   private int rightTail = 0;
   private final float[] keyAnim = new float[9];
   private final boolean[] keyStatesBuf = new boolean[9];
   private final long[] lastFrameNanos = new long[1];

   public KeystrokesModule() {
      super("Keystrokes", "Displays WASD, Space, and mouse click tiles with live CPS.", false, 12.0F, 290.0F, 88.0F, 94.0F);
   }

   public void recordLeftClick() {
      long now = System.currentTimeMillis();
      this.leftClicks[this.leftTail & CLICK_BUF_MASK] = now;
      this.leftTail++;
      if (this.leftTail - this.leftHead > CLICK_BUF_SIZE) {
         this.leftHead = this.leftTail - CLICK_BUF_SIZE;
      }
      this.pruneLeft(now);
   }

   public void recordRightClick() {
      long now = System.currentTimeMillis();
      this.rightClicks[this.rightTail & CLICK_BUF_MASK] = now;
      this.rightTail++;
      if (this.rightTail - this.rightHead > CLICK_BUF_SIZE) {
         this.rightHead = this.rightTail - CLICK_BUF_SIZE;
      }
      this.pruneRight(now);
   }

   public int getLeftCps() {
      this.pruneLeft(System.currentTimeMillis());
      return this.leftTail - this.leftHead;
   }

   public int getRightCps() {
      this.pruneRight(System.currentTimeMillis());
      return this.rightTail - this.rightHead;
   }

   private void pruneLeft(long now) {
      while (this.leftHead < this.leftTail && now - this.leftClicks[this.leftHead & CLICK_BUF_MASK] > 1000L) {
         this.leftHead++;
      }
   }

   private void pruneRight(long now) {
      while (this.rightHead < this.rightTail && now - this.rightClicks[this.rightHead & CLICK_BUF_MASK] > 1000L) {
         this.rightHead++;
      }
   }

   private static String formatCps(int cps) {
      return cps >= 0 && cps < CPS_LABELS.length ? CPS_LABELS[cps] : cps + " CPS";
   }

   @Override
   public void renderHud(DrawContext context, float tickDelta, boolean previewMode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      TextRenderer tr = mc.textRenderer;
      float dt = frameDeltaSeconds(this.lastFrameNanos);
      int accent = this.accentHighlight.isEnabled() ? ThemeManager.INSTANCE.getSmoothAccentColor() : -1379585;
      boolean glass = HudStyleRenderer.isGlassStyle();
      float keySize = 24.0F;
      float gap = 3.5F;
      boolean centerCpsLayout = glass && this.showMouse.isEnabled() && this.showCps.isEnabled();
      this.width = centerCpsLayout ? 96.0F : keySize * 3.0F + gap * 2.0F;
      float row3H = centerCpsLayout ? 20.0F : 24.0F;
      float spaceH = glass ? 18.0F : 15.0F;
      float modH = 15.0F;
      float totalH = keySize * 2.0F + gap;
      if (this.showMouse.isEnabled()) {
         totalH += gap + row3H;
      }

      if (this.showSpace.isEnabled()) {
         totalH += gap + spaceH;
      }

      if (this.showModifiers.isEnabled()) {
         totalH += gap + modH;
      }

      this.height = totalH;
      boolean wDown = mc.options.forwardKey.isPressed() || previewMode && System.currentTimeMillis() / 900L % 3L != 0L;
      boolean aDown = mc.options.leftKey.isPressed();
      boolean sDown = mc.options.backKey.isPressed();
      boolean dDown = mc.options.rightKey.isPressed();
      boolean lmbDown = mc.options.attackKey.isPressed() || previewMode && System.currentTimeMillis() / 700L % 4L == 0L;
      boolean rmbDown = mc.options.useKey.isPressed();
      boolean spaceDown = mc.options.jumpKey.isPressed();
      boolean shiftDown = mc.options.sneakKey.isPressed();
      boolean ctrlDown = mc.options.sprintKey.isPressed();
      this.keyStatesBuf[0] = wDown;
      this.keyStatesBuf[1] = aDown;
      this.keyStatesBuf[2] = sDown;
      this.keyStatesBuf[3] = dDown;
      this.keyStatesBuf[4] = lmbDown;
      this.keyStatesBuf[5] = rmbDown;
      this.keyStatesBuf[6] = spaceDown;
      this.keyStatesBuf[7] = shiftDown;
      this.keyStatesBuf[8] = ctrlDown;
      float lerpRate = Math.min(1.0F, dt * 20.0F);

      for (int i = 0; i < 9; i++) {
         this.keyAnim[i] = this.keyAnim[i] + ((this.keyStatesBuf[i] ? 1.0F : 0.0F) - this.keyAnim[i]) * lerpRate;
      }

      float wasdW = keySize * 3.0F + gap * 2.0F;
      float wasdOffX = (this.width - wasdW) * 0.5F;
      this.drawKeyTile(context, tr, "W", null, wasdOffX + keySize + gap, 0.0F, keySize, keySize, this.keyAnim[0], accent);
      float row2Y = keySize + gap;
      this.drawKeyTile(context, tr, "A", null, wasdOffX, row2Y, keySize, keySize, this.keyAnim[1], accent);
      this.drawKeyTile(context, tr, "S", null, wasdOffX + keySize + gap, row2Y, keySize, keySize, this.keyAnim[2], accent);
      this.drawKeyTile(context, tr, "D", null, wasdOffX + (keySize + gap) * 2.0F, row2Y, keySize, keySize, this.keyAnim[3], accent);
      float nextY = row2Y + keySize + gap;
      if (this.showMouse.isEnabled()) {
         if (centerCpsLayout) {
            float btnW = 28.0F;
            float cpsW = this.width - btnW * 2.0F - gap * 2.0F;
            this.drawKeyTile(context, tr, "LMB", null, 0.0F, nextY, btnW, row3H, this.keyAnim[4], accent);
            int cpsVal = this.getLeftCps();
            if (cpsVal == 0 && previewMode) {
               cpsVal = 14;
            }

            String cpsTxt = formatCps(cpsVal);
            float cpsH = 14.0F;
            float cpsY = nextY + (row3H - cpsH) * 0.5F;
            HudStyleRenderer.drawGlassSubPill(context, btnW + gap, cpsY, cpsW, cpsH, 6.0F, 1.0F);
            float cScale = 0.72F;
            float cw = HudRenderUtil.getScaledTextWidth(tr, cpsTxt, cScale);
            int cpsCol = cpsVal >= 15 ? -34666 : (cpsVal >= 10 ? -8719617 : -854273);
            HudRenderUtil.drawScaledText(
               context, tr, cpsTxt, btnW + gap + (cpsW - cw) * 0.5F, cpsY + (cpsH - 8.0F * cScale) * 0.5F + 0.4F, cScale, cpsCol, false
            );
            this.drawKeyTile(context, tr, "RMB", null, this.width - btnW, nextY, btnW, row3H, this.keyAnim[5], accent);
         } else {
            float mouseW = (this.width - gap) * 0.5F;
            String lCps = this.showCps.isEnabled() ? formatCps(this.getLeftCps()) : null;
            String rCps = this.showCps.isEnabled() ? formatCps(this.getRightCps()) : null;
            this.drawKeyTile(context, tr, "LMB", lCps, 0.0F, nextY, mouseW, row3H, this.keyAnim[4], accent);
            this.drawKeyTile(context, tr, "RMB", rCps, mouseW + gap, nextY, mouseW, row3H, this.keyAnim[5], accent);
         }

         nextY += row3H + gap;
      }

      if (this.showSpace.isEnabled()) {
         this.drawSpaceTile(context, tr, 0.0F, nextY, this.width, spaceH, this.keyAnim[6], accent, glass);
         nextY += spaceH + gap;
      }

      if (this.showModifiers.isEnabled()) {
         float halfW = (this.width - gap) * 0.5F;
         this.drawKeyTile(context, tr, "SHIFT", null, 0.0F, nextY, halfW, modH, this.keyAnim[7], accent);
         this.drawKeyTile(context, tr, "CTRL", null, halfW + gap, nextY, halfW, modH, this.keyAnim[8], accent);
      }
   }

   private void drawKeyTile(DrawContext context, TextRenderer tr, String label, String subLabel, float x, float y, float w, float h, float press, int accent) {
      HudStyleRenderer.drawKeyTile(context, x, y, w, h, press, accent);
      int textColor = HudStyleRenderer.getKeyTileTextColor(press, accent);
      boolean shadow = !HudStyleRenderer.isGlassStyle() || !(press > 0.45F);
      float mainScale = label.length() > 1 ? 0.86F : 1.0F;
      if (subLabel == null) {
         float tw = HudRenderUtil.getScaledTextWidth(tr, label, mainScale);
         HudRenderUtil.drawScaledText(context, tr, label, x + (w - tw) * 0.5F, y + (h - 8.0F * mainScale) * 0.5F + 0.4F, mainScale, textColor, shadow);
      } else {
         float tw = HudRenderUtil.getScaledTextWidth(tr, label, 0.88F);
         HudRenderUtil.drawScaledText(context, tr, label, x + (w - tw) * 0.5F, y + 4.0F, 0.88F, textColor, shadow);
         float subScale = 0.68F;
         float sw = HudRenderUtil.getScaledTextWidth(tr, subLabel, subScale);
         int subColor = HudStyleRenderer.isGlassStyle() && press > 0.45F ? -15062984 : ThemeManager.INSTANCE.lerpColor(-6641476, accent, press * 0.7F);
         HudRenderUtil.drawScaledText(context, tr, subLabel, x + (w - sw) * 0.5F, y + 14.2F, subScale, subColor, false);
      }
   }

   private void drawSpaceTile(DrawContext context, TextRenderer tr, float x, float y, float w, float h, float press, int accent, boolean glass) {
      HudStyleRenderer.drawKeyTile(context, x, y, w, h, press, accent);
      if (glass) {
         int textColor = HudStyleRenderer.getKeyTileTextColor(press, accent);
         boolean shadow = press <= 0.45F;
         float scale = 0.88F;
         float tw = HudRenderUtil.getScaledTextWidth(tr, "SPACE", scale);
         HudRenderUtil.drawScaledText(context, tr, "SPACE", x + (w - tw) * 0.5F, y + (h - 8.0F * scale) * 0.5F + 0.4F, scale, textColor, shadow);
      } else {
         float barW = 28.0F;
         float barX = x + (w - barW) * 0.5F;
         float barY = y + (h - 2.0F) * 0.5F;
         int barColor = ThemeManager.INSTANCE.lerpColor(-858069259, accent, press);
         HudRenderUtil.drawRoundedRect(context, barX, barY, barW, 2.0F, HudStyleRenderer.isHardStyle() ? 0.0F : 1.0F, barColor);
      }
   }
}
