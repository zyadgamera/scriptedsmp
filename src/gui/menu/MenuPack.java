package vexbot.gui.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import net.minecraft.class_11555;
import net.minecraft.class_155;
import net.minecraft.class_2720;
import net.minecraft.class_3222;
import net.minecraft.class_3264;
import net.minecraft.server.MinecraftServer;
import vexbot.gui.SettingsMenu;
import vexbot.i18n.VexText;
import vexbot.util.BotIdentity;
import vexbot.voice.PackHttp;
import vexbot.voice.VoiceLines;

public final class MenuPack {
   private static final String PATH = "/vexbot-ui/";
   private static final UUID PACK_ID = UUID.nameUUIDFromBytes("vexbot:ui-pack".getBytes(StandardCharsets.UTF_8));
   private static volatile byte[] zip;
   private static volatile String sha1;
   private static final Map<UUID, String> OFFERED = new ConcurrentHashMap<>();
   private static final Set<UUID> LOADED = ConcurrentHashMap.newKeySet();

   private MenuPack() {
   }

   private static String packMeta() {
      class_11555 f = class_155.method_16673().method_70592(class_3264.field_14188);
      JsonArray v = new JsonArray();
      v.add(f.comp_4416());
      v.add(f.comp_4417());
      JsonObject pack = new JsonObject();
      pack.addProperty("description", "VexBot settings menu");
      pack.addProperty("pack_format", f.comp_4416());
      pack.add("min_format", v);
      pack.add("max_format", v);
      JsonObject root = new JsonObject();
      root.add("pack", pack);
      return root.toString();
   }

   private static void put(ZipOutputStream out, String name, byte[] data) throws IOException {
      ZipEntry e = new ZipEntry(name);
      e.setTime(0L);
      e.setMethod(8);
      out.putNextEntry(e);
      out.write(data);
      out.closeEntry();
   }

   private static synchronized void buildOnce() {
      if (zip == null) {
         try {
            byte[] assets = Base64.getDecoder()
               .decode(
                  "UEsDBBQAAAAIAAAAIQBcYegdiwAAANQAAAAgAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3NoaWZ0Lmpzb24ljEEKwjAUBe/y13XRqEVyFXER2izcaGilICHQht/iskfoCT2D78XdwAwTJfTP8d75fhB7jfJ6By9WhuBaL5W4bnSP1sNF+U6z2ENdATLAEBRwInwAF8LGpiHtoCOreQI1zDKpNgwzQ3Nmqfhyq9iyV1xZK6ZMFWlZKpbluOBThivg/1sRYZfSLf0AUEsDBBQAAAAIAAAAIQByHxOEZQAAAGwAAAAdAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3VpLmpzb26rViooyi/LTEktKlayiq5WKqksSFWyUkrKLMlNLFDSUUrLzAHxy1IrkvJL4kszrdLy80r0CxLzUnP0CvLSgSoSi5NT80qUrIyMdJQyUjPTM0BsEwMdpeSMRLChSu86GpRia2NrAVBLAwQUAAAACAAAACEAewicVWYBAADaBgAAHwAAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTAwLmpzb27tlNlOg0AYhV+ljrvSTWupuO/7vltqHWCAUQoIU2xFjNtlL1xfs8/gFBPTppGEC5uYlIsT5vDnfMN/cVxgWoaDJWTZgMu6gJRNBDhgm1BEgAFQcqAuIvrNBRHApTyP+ZkRMClAkw7JWKudC1hHogVlwsmGTuLQFjGOmbpSi7FFpBPARdkMA1SEFZUe6KuoQp8L+GKCPn+n9A4tQEQ6eNDZ1d3T29c/MMhEY3HqJZJDw6mRNJsZ5cbGJyanqDU9Mzs3v7C4tLyyura+sblFre2d3b39g8Oj45PTLM/nzvLUO4eCKCFZUfHFpVbQDWqZV5ZNis51qXzj3np3rfy3NqKN+GeIXEBZOagkGCRfxN9lRQxF0VBQWyUTdXVVrdzTuWrlIQxDJJYmGKVASKoB8hgm3qYlbiOtKT5dF882xD+FiRegpAQvKNkQ/hxqNSo27aZw9tfwF3/7r76++fru64evnxSd874AUEsDBBQAAAAIAAAAIQD3kfczZwEAANoGAAAfAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxMDcuanNvbu2U2U6DQBiFX6WOu1LbWmor7vu+75ZaBxhglALCFFsR43bZC9fX7DM4xcS0aSThwiYmnYuTzJk/54P/4rjAtAwHS8iyAZd1ASmbCHDANqGIAAOg5EBdRPTNBRHAsZ7H/MwImBSgSYdkrNXuBawj0YIy4WRDJzFoixgPmbpSi7FFpBPARTMpBqgIKyq9ZBggqtDnAr4Yp+fvlH5DCxCRDh50dnX39Pb1Dwwy0aEY9eKJ4SSbGklnRrmx8YnJKWpNz8zOzS8sLi2vrK6tb2xuUWt7Z3dv/+Dw6PjkNMvzubM89c6hIEpIVlR8cakVdINa5pVlk6JzXSrfuLfeXSv/rY1oI/4ZIhdQVg4qCQbJF/F3WRFDUTQU1FaJeF1dVSv3dK5aeQjDEImlCUYpEMI2QB7DxNu0xG2kNcUn6+LTDfFPYeIFKCnBC0o0hD+HWo2KTbspnP01/MXf/quvb76++/rh6ydF57wvUEsDBBQAAAAIAAAAIQDa+H3cZwEAANoGAAAfAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxMDkuanNvbu2U2U7CQBiFXwXHXYuAsln3fd93AXHaTtvR0tbOUMFa43bJhetr8gwONTEQYpNeSGLCXJxkzvw5X/tfHAeYlmFjCVkE8BkH0LKJAA+ICUUEOAAlG+oiYm8OCAE+7rrcz4yAaQGabEjGWu1ewDoSLShTXjZ0GoFExHjI1JVaDBGRTgEfTqc4oCKsqOyS5oCoQo8LssUoO3+n7BtagAh1ZEFnV3dPb1//wCAXHoowLxobHoknkqn0KD82PjE5xazpmdm5+YXFpeWV1bX1jc0tZm3v7O7tHxweHZ+cZrLZ3FmeeedQECUkKyq+uNQKusEs88oitGhfl8o3zq1718p/ayPaiH+GyPmUlY1KgkHzRfxdVtRQFA35tVUsWldX1co9m6tWHoIwRGppglHyhcQbII9B4gkrcYK0pvhEXXyqIf4pSLwAJcV/QbGG8OdAq1GxSZrCk7+Gv3jbf/X0zdN3Tz88/WTonPsFUEsDBBQAAAAIAAAAIQAQ+8GVZgEAANoGAAAfAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxMTguanNvbu2U2U6DQBiFX6WOu9JN6Yb7vu+7ba0DDDBKAWGKrYhxu+yF62v2GZxiYto0knBhE5POxUnmzJ/zwX9xHGCYuo1FZFqAyzqAVAwEOGAZUECAAVC0oSYg+uaAEOBY12V+ZnhMitCgQxJW6/ci1pBgQolwkq6RKLQEjCOGJtdjLAFpBHDhTJIBCsKyQi9pBggK9LggV4rR83dKv6ENiFBXDnT39Pb1DwwODTPhSJR6sfjIKJtIptIZbmx8YnKKWtMzs3PzC4tLyyura+sbm1vU2t7Z3ds/ODw6PjnN5nL5swL1ziEviEiSFXxxqRY1nVrGlWmRkn1drtw4t+5dO/+tg+gg/hki71NWNirzOimU8HdZEV2WVeTXVvFYQ13Vqvd0rlZ9CMIQiKnyetkXwjZBHoPEW7TELaS2xLMN8amm+Kcg8TwUZf8FxZvCnwOtRsGG1RKe+DX8xdv+q6dvnr57+uHpJ0Xn3S9QSwMEFAAAAAgAAAAhAI7wVadmAQAA1AYAAB4AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTEyLmpzb27tlNlOg0AYhV+ljruiLbXaivu+77ul1mEYYJQCwrS2Isbtsheur9lncIpJY5tIwoVNTMrFyczhz3fgvzgusGyzQGRsO0BIu4CWLAwE4FgQYcABKBeggTB754IIEBKex9VmJEJz0GJDCtGr9xwxMLKhQgXFNGgUOoiQQctQqxgHYYMCgY9xQMNE1dg5xQGkQT8WiPkYe/5O2Sc0ISLSJoL2js6u7p7evn5uYDDKvBgfH0oMjyRTo8LY+MTkFLOmZ2bn5hcWl5ZXVtfWNza3mLW9s7u3f3B4dHxymhbFzFmWeedQQjJWVI1cXOo5w2SWdWU7NF+4LpZu3Fvvrpn/1opoRfyziExAVxVwUTJpNk++u4qaqqrjgLKqnmttVSnfs7FK+SFMBKK2LpnFoIxEXcZjGLrDGtzBeiM9/oOerKM/haFLUFYDt8PXsZ9D7UUjltPI5n9lv/ibf/X1zdd3Xz98/WTJGe8LUEsDBBQAAAAIAAAAIQCHr6XZaQEAAOAGAAAfAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxMjUuanNvbu2U2U7CQBiFXwXHXQu0gIJ13/d9lyJO22k7WtraDgjWGrdLLlxfk2dwqImBEDG9kMSEXpxkzvw538w0OS6wbLOAZWQ7gE+7gJQsBHjgWFBCgAFQLkBDQnTPBSHAJzyP+Z4RMclBiw4pWK+uc9hAkg0VwiumQaLQkTCOWIZajXEkZBDAhzk2zgANYVWjqxQDJA36YCDkWfr9ndJDtAAR6hBAZ1d3T29f/8AgE45EqcdysXhiaDiZGuFHx8YnJqk1NT0zOze/sLi0vLK6tr6xSa2t7Z3dvf2Dw6Pjk7QgZE6z1DuDoiQjRdXw+YWeM0xqWZe2Q/KFq2Lp2r3xblt5tzaijfhniEyTtiqgomiSbB5/tRUxVVVHTeuKY2v6qlK+o4OV8n0QiERsXTSLzSmJOspDkHyH9riD9MZ8riY/WZf/GCRfhLL6yxtxdelPgV5Hw5bTmB77Mf3Z/wMvvr76+ubru68flJ3xPgFQSwMEFAAAAAgAAAAhAO8JRcdpAQAA4AYAAB8AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTEyNy5qc29u7ZTZTsJAGIVfBcddC7RSBOu+7/suRZyWaTta2toOFcQat0suXF+TZ3CoiYEQMb2QxIRenGTO/DnfzDQ5JWDZpouzyHaAkCoBUrQQEIBjQRkBBsCsCw0Z0b0SCAGB9zzme0bCJActOqRgvbrOYQPJNlSIoJgGiUJHxjhiGWo1xpGRQYAQ5tg4AzSEVY2ukgyQNeiDgZhn6fd3Sg/RAkSoQwSdXd09vX39A4NMOBKlHssNxfj4cCI5IoyOjU9MUmtqemZ2bn5hcWl5ZXVtfWOTWlvbO7t7+weHR8cnKVFMn2aodwYlOYsUVcPnF3rOMKllXdoOybtXheJ16ca7beXd2og24p8h0k3aykUFySSZPP5qK2Kqqo6a1hXH1vRVpXxHByvl+yAQmdi6ZBaaU/g6ykOQfIf2uIP0xvxYTX6iLv8xSL4Es+ovb8TVpT8Feh0NW05jOv9j+rP/B158ffX1zdd3Xz8oO+19AlBLAwQUAAAACAAAACEAdyaqqGgBAADgBgAAHwAAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTUwLmpzb27tlNlOg0AYhV+ljrvShVrbivu+77ul1gEGGKWAMMVWxLhd9sL1NfsMTjExbRpruLCJSbk4Yc78+Q7MJMcFpmU4WEKWDbiMC0jJRIADtglFBBgAJQfqIqJ7LggBLuF5zPeMgEkemnRIxlp1ncc6Ei0oE042dBKFtohxxNSVKsYWkU4AF2bjaQaoCCsqXdFXUYV+MOALMfr8ndKPaEFEqIMHnV3dPb19/QODTDgSpV6MjQ8lhpOp9Ag3OjY+MUmtqemZ2bn5hcWl5ZXVtfWNTWptbe/s7u0fHB4dn2R4Pnuao94ZFEQJyYqKzy+0vG5Qy7y0bFJwroqla/fGu23lv7Uj2hH/LCLbpK0cVBQMkivgr7YihqJoqGldsbGavqqU7+hgpXwfJEQkliYYxeYpibqUhyB8m/a4jbRGfrKGn6rjPwbhC1BSfjkjto7+FOh0VGzajfTUj/Rn/wZefH319c3Xd18/aHbW+wRQSwMEFAAAAAgAAAAhAA1SynhpAQAA4AYAAB8AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTE1Ny5qc29u7ZTZToNAGIVfpY670gVLbcV93/fdUusAA4xSQJjWVsS4XfbC9TX7DE4xMW0aa7iwiUm5OMmc+XO+mSE5LrBss4BlZDuAT7uAlCwEeOBYUEKAAVAuQENCdM8FIcBznsd8z4iY5KBFhxSsV9c5bCDJhgrhFdMgUehIGEcsQ63GOBIyCODDbDzBAA1hVaOrFAMkDfpgIORj9Ps7pYdoASLUIYDOru6e3r7+gUEmHIlSL8YOxbnEcDI1wo+OjU9MUmtqemZ2bn5hcWl5ZXVtfWOTWlvbO7t7+weHR8cnaUHInGapdwZFSUaKquHzCz1nmNSyLm2H5AtXxdK1e+PdtvJubUQb8c8QmSZtVUBF0STZPP5qK2Kqqo6a1hUbq+mrSvmODlbK90EgErF10Sw2p3B1lIcg+Q7tcQfpjfnxmvxkXf5jkHwRyuovb8TWpT8Feh0NW05jOvdj+rP/B158ffX1zdd3Xz8oO+N9AlBLAwQUAAAACAAAACEAHkajBGgBAADgBgAAHwAAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTU5Lmpzb27tlNlOg0AYhV9Fx13pgl3Ffd/33VLrAAOMUkCYYiti3C574fqafQanmJg2jTVc2MSkXJxkzvw538yQHBeYluFgCVk24DIuICUTAQ7YJhQRYACUHKiLiO65oANwcc9jvmcETPLQpEMy1qrrPNaRaEGZcLKhkwi0RYzDpq5UY2wR6QRwITaWYoCKsKLSVZoBogp9MOALUfr9ndJDtADR0cmDru6e3r7+gcEhJhSOUC/KDsfiiWQqPcKNjo1PTFJranpmdm5+YXFpeWV1bX1jk1pb2zu7e/sHh0fHJxmez57mqHcGBVFCsqLi8wstrxvUMi8tmxScq2Lp2r3xblt5tzaijfhniGyTtnJQUTBIroC/2ooYiqKhpnXFRmv6qlK+o4OV8n0QiEgsTTCKzSnxOspDkHyb9riNtMb8RE1+qi7/MUi+ACXllzdi69KfAr2Oik27MT35Y/qz/wdefH319c3Xd18/KDvrfQJQSwMEFAAAAAgAAAAhAHVUGUhoAQAA4AYAAB8AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTE2OC5qc29u7ZTZToNAGIVfpY670gWli7jv+75bah1ggFEKCNPaihi3y164vmafwSkmpk1jDRc2MSkXJ5kzf843MyTHBZZtFrCMbAfwaReQkoUADxwLSggwAMoFaEiI7rkgBHjO85jvGRGTHLTokIL16jqHDSTZUCG8YhokCh0J44hlqNUYR0IGAXyY5RIM0BBWNbpKMUDSoA8GQj5Gv79TeogWIEIdAujs6u7p7esfGGTCkSj1YuzQMBdPJFMj/OjY+MQktaamZ2bn5hcWl5ZXVtfWNzaptbW9s7u3f3B4dHySFoTMaZZ6Z1CUZKSoGj6/0HOGSS3r0nZIvnBVLF27N95tK+/WRrQR/wyRadJWBVQUTZLN46+2Iqaq6qhpXbGxmr6qlO/oYKV8HwQiEVsXzWJzCldHeQiS79Aed5DemM/V5Cfr8h+D5ItQVn95I7Yu/SnQ62jYchrT4z+mP/t/4MXXV1/ffH339YOyM94nUEsDBBQAAAAIAAAAIQDgRUXCaAEAAOAGAAAfAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxNzUuanNvbu2U2U6DQBiFX0XHXelCF1tx3/d9t9Q6wACjFBCm2IoYt8teuL5mn8EpJqZNYw0XNjEpFyeZM3/ONzMkxwWmZThYQpYNuIwLSMlEgAO2CUUEGAAlB+oionsu6ABcwvOY7xkBkzw06ZCMteo6j3UkWlAmnGzoJAJtEeOwqSvVGFtEOgFciE3GGaAirKh0lWaAqEIfDPhClH5/p/QQLUB0dPKgq7unt69/YHCICYUj1IuysXgiOZxKj3CjY+MTk9Samp6ZnZtfWFxaXlldW9/YpNbW9s7u3v7B4dHxSYbns6c56p1BQZSQrKj4/ELL6wa1zEvLJgXnqli6dm+821berY1oI/4ZItukrRxUFAySK+CvtiKGomioaV2x0Zq+qpTv6GClfB8EIhJLE4xic0qijvIQJN+mPW4jrTGfrclP1eU/BskXoKT88kZsXfpToNdRsWk3psd+TH/2/8CLr6++vvn67usHZWe9T1BLAwQUAAAACAAAACEAiOOl3GkBAADgBgAAHwAAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTc3Lmpzb27tlNlOg0AYhV+ljrvSBUttxX3f991S6wADjFJAmNZWxLhd9sL1NfsMTjExbRpruLCJSbk4yZz5c76ZITkusGyzgGVkO4BPu4CULAR44FhQQoABUC5AQ0J0zwUhwHOex3zPiJjkoEWHFKxX1zlsIMmGCuEV0yBR6EgYRyxDrcY4EjII4MNsIsEADWFVo6sUAyQN+mAg5GP0+zulh2gBItQhgM6u7p7evv6BQSYciVIvxg7FucRwMjXCj46NT0xSa2p6ZnZufmFxaXlldW19Y5NaW9s7u3v7B4dHxydpQcicZql3BkVJRoqq4fMLPWeY1LIubYfkC1fF0rV749228m5tRBvxzxCZJm1VQEXRJNk8/morYqqqjprWFRur6atK+Y4OVsr3QSASsXXRLDancHWUhyD5Du1xB+mN+fGa/GRd/mOQfBHK6i9vxNalPwV6HQ1bTmM692P6s/8HXnx99fXN13dfPyg7430CUEsDBBQAAAAIAAAAIQD2xMMraAEAAOAGAAAfAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxODguanNvbu2U2U6DQBiFX6WOu9IFpYu47/u+W2odYIBRCgjT2ooYt8teuL5mn8EpJqZNYw0XNjEpFyeZM3/ONzMkxwWWbRawjGwH8GkXkJKFAA8cC0oIMADKBWhIiO65IAR4zvOY7xkRkxy06JCC9eo6hw0k2VAhvGIaJAodCeOIZajVGEdCBgF8mE0kGKAhrGp0lWKApEEfDIR8jH5/p/QQLUCEOgTQ2dXd09vXPzDIhCNR6sXYoWEunkimRvjRsfGJSWpNTc/Mzs0vLC4tr6yurW9sUmtre2d3b//g8Oj4JC0ImdMs9c6gKMlIUTV8fqHnDJNa1qXtkHzhqli6dm+821berY1oI/4ZItOkrQqoKJokm8dfbUVMVdVR07piYzV9VSnf0cFK+T4IRCK2LprF5hSujvIQJN+hPe4gvTGfq8lP1uU/BskXoaz+8kZsXfpToNfRsOU0psd/TH/2/8CLr6++vvn67usHZWe8T1BLAwQUAAAACAAAACEA26M2TWYBAADUBgAAHgAAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MjguanNvbu2U2U6DQBiFX6WOu1LbKl3Efd/33VLrAAOMUkCYYiti3C574fqafQanmJi2iSRc2MSkXJzAmT/fYf6L4wLTMhwsIcsGXNYFpGwiwAHbhCICDICSA3UR0TMXRADHeh7zMyNgUoAmHZKxVvsuYB2JFpQJJxs6iUFbxHjI1JUaxhaRTgAXTTFARVhR6XuGAaIK/VjAF+P0+Tulv9CCiEgHDzq7unt6+/oHBpnoUIx68cTwCJtMpTOj3Nj4xOQUtaZnZufmFxaXlldW19Y3Nreotb2zu7d/cHh0fHKa5fncWZ5651AQJSQrKr641Aq6QS3zyrJJ0bkulW/cW++ulXdrR7Qj/llELqCrHFQSDJIv4u+uIoaiaCigrBLxuraqVu7pWLXyECZCJJYmGKWgDLYh4zEM3aYNbiOtmc7W0dMN9KcwdAFKSuB2Eg3s51B7UbFpN7OTv7Jf/M2/+vrm67uvH75+0uSc9wVQSwMEFAAAAAgAAAAhAFj00UtmAQAA1AYAAB4AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTMxLmpzb27tlNlOg0AYhV+ljrvSTattcd/3fbetdRgGGKWAMMVWxLhd9sL1NfsMTjExbRNJuLCJSbk4gTN/vsP8F8cBhqnbRMSmBfiMA2jZwIAHlgERBhyAog01hNmZA0KAT7gu9zMjEFqABhuSiFr7LhANIxNKlJd0jUahhQiJGJpcw1gIaxTw4TQHFExkhb2nOIAU6MWCbDHGnr9T9gstiAh1ZEFnV3dPb1//wCAXjkSZF4sPDSdGRpOpND82PjE5xazpmdm5+YXFpeWV1bX1jc0tZm3v7O7tHxweHZ+cZrLZ3FmeeedQQCKWZIVcXKoFTWeWcWVatGhfl8o3zq1718q7tSPaEf8sIufTVTYuCTrNF8l3V1FdllXsU1bxWF1bVSv3bKxaeQgSgaipCnrJLyPRkPEYhG6xBrew2kxP1tGTDfSnIHQBirLvduIN7OdAe1GIYTWzU7+yX7zNv3r65um7px+efrLknPsFUEsDBBQAAAAIAAAAIQAbJ4cXZwEAANgGAAAeAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kzMi5qc29u7ZTZToNAGIVfpY670k2rbXHf9323rXUYBhilgDDFVsS4XfbC9TX7DE4xaWwTSbiwiUm5OGEOf843/BfHAYap20TEpgX4jANo2cCAB5YBEQYcgKINNYTZNweEAJ9wXa4+IxBagAYbkohaOxeIhpEJJcpLukaj0EKERAxNrsVYCGsU8OF4jAMKJrLCDikOIAV6XJAtxtjzd8ru0AJEqCMLOru6e3r7+gcGuXAkyrxYfGg4MTKaTKX5sfGJySlmTc/Mzs0vLC4tr6yurW9sbjFre2d3b//g8Oj45DSTzebO8sw7hwISsSQr5OJSLWg6s4wr06JF+7pUvnFu3btW/lsb0Ub8M0TOp6xsXBJ0mi+S77Kiuiyr2K+tau/1uqpW7tlctfIQhIGoqQp6yReSaIA8Bom3WIlbWG2OT/1ITzakPwVJF6Ao++8n3hD+HGgzCjGs5vD0r9kv3u5fPX3z9N3TD08/GTnnfgFQSwMEFAAAAAgAAAAhAM5m9aRnAQAA2gYAAB4AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTQ2Lmpzb27tlNlOg0AYhV+ljrtSu6GtuO/7vltqHWCAUQoIU2xFjNtlL1xfs8/gFBPTppGEC5uYdC5OMmf+nA/+i+MC0zIcLCHLBlzWBaRsIsAB24QiAgyAkgN1EdE3F0QAx3oe8zMjYFKAJh2SsVa7F7CORAvKhJMNncSgLWI8ZOpKLcYWkU4AF02yDFARVlR6yTBAVKHPBXwxTs/fKf2GFiAiHTzo7Oru6e3rHxhkokMx6sUTyRQ7PJLOjHJj4xOTU9Sanpmdm19YXFpeWV1b39jcotb2zu7e/sHh0fHJaZbnc2d56p1DQZSQrKj44lIr6Aa1zCvLJkXnulS+cW+9u1b+WxvRRvwzRC6grBxUEgySL+LvsiKGomgoqK0S8bq6qlbu6Vy18hCGIRJLE4xSIIRtgDyGibdpidtIa4pP1sWnG+KfwsQLUFKCF5RoCH8OtRoVm3ZTeOrX8Bd/+6++vvn67uuHr58UnfO+AFBLAwQUAAAACAAAACEAQUBgYWgBAADaBgAAHgAAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95NTMuanNvbu2U2U7CQBiFXwXHXQu0gAJ13/d9lyJOh6EdLW1thwpWjNslF66vyTM41MSAxiZcSGLCXJxkzvw5X/tfHBeYluGQLLZsIKZcQEsmBiKwTYgw4ADMOlBHmL25IADEWLnMfc3IhOahyYZyRKvd80THyII5KuYMnYahjQgJmbpSi7ER1ikQg1GBAyomisouCQ4gFXpcIBV4dv5O2Te0ABHokEBnV3dPb1//wCAXDIWZxwuRaGxoOJ5IiiOjY+MTzJqcmp6ZnZtfWFxaXlldW99g1ubW9s7u3v7B4dFxSpLSJxnmnUIZZXFOUcnZuZbXDWaZF5ZNC85lsXTlXpdvWvlvbUQb8c8QaZ+ycnBRNmimQD7LihqKomG/thL4urqqVm7ZXLVy1wwDUUuTjaIvJNYAuW8m3mYlbmPte3wkWRcfb4h/aCZehlnFf0FCQ/hjU6tRiWn/COd/DX/ytv/s6Yunr56+efrO0OnyB1BLAwQUAAAACAAAACEAvdl+lGcBAADaBgAAHgAAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95NTUuanNvbu2U2U6DQBiFX6WOu1Jb2mor7vu+75ZaBxhglALCFFsR43bZC9fX7DM4xcS0aSThwiYmnYuTzJk/54P/4rjAtAwHS8iyAZd1ASmbCHDANqGIAAOg5EBdRPTNBRHApTyP+ZkRMClAkw7JWKvdC1hHogVlwsmGTmLQFjEeMnWlFmOLSCeAiyaTDFARVlR6yTBAVKHPBXwxTs/fKf2GFiAiHTzo7Oru6e3rHxhkokMx6sXZRDI1PJLOjHJj4xOTU9Sanpmdm19YXFpeWV1b39jcotb2zu7e/sHh0fHJaZbnc2d56p1DQZSQrKj44lIr6Aa1zCvLJkXnulS+cW+9u1b+WxvRRvwzRC6grBxUEgySL+LvsiKGomgoqK3YeF1dVSv3dK5aeQjDEImlCUYpEJJqgDyGibdpidtIa4pn6+LTDfFPYeIFKCnBC2Ibwp9DrUbFpt0Unvg1/MXf/quvb76++/rh6ydF57wvUEsDBBQAAAAIAAAAIQAyPRZpZwEAANoGAAAeAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3k2NC5qc29u7ZTZToNAGIVfpY670pbWaivu+77vlloHGGCUAsIUWxHjdtkL19fsMzjFxLRpJOHCJiadi5PMmT/ng//iuMC0DAdLyLIBl3UBKZsIcMA2oYgAA6DkQF1E9M0FEcClPI/5mREwKUCTDslYq90LWEeiBWXCyYZO4tAWMY6ZulKLsUWkE8BFU0kGqAgrKr1kGCCq0OcCvsjS83dKv6EFiEgHDzq7unt6+/oHBploLE49NpEcSg2PpDOj3Nj4xOQUtaZnZufmFxaXlldW19Y3Nreotb2zu7d/cHh0fHKa5fncWZ5651AQJSQrKr641Aq6QS3zyrJJ0bkulW/cW++ulf/WRrQR/wyRCygrB5UEg+SL+LusiKEoGgpqqwRbV1fVyj2dq1YewjBEYmmCUQqEpBogj2HibVriNtKa4tm6+HRD/FOYeAFKSvCCEg3hz6FWo2LTbgpP/Br+4m//1dc3X999/fD1k6Jz3hdQSwMEFAAAAAgAAAAhAAkwyMNmAQAA2gYAAB4AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTcxLmpzb27tlNlOg0AYhV+ljrvSTdG2uO/7vltqHWCAUQoIU2xFjNtlL1xfs8/gFBPTppGEC5uYdC5OMmf+nA/+i+MC0zIcLCHLBlzWBaRsIsAB24QiAgyAkgN1EdE3F0QAx3oe8zMjYFKAJh2SsVa7F7CORAvKhJMNncShLWIcM3WlFmOLSCeAi7IZBqgIKyq9pBkgqtDnAr6YoOfvlH5DCxCRDh50dnX39Pb1Dwwy0Viceonk0DA7MppKZ7ix8YnJKWpNz8zOzS8sLi2vrK6tb2xuUWt7Z3dv/+Dw6PjkNMvzubM89c6hIEpIVlR8cakVdINa5pVlk6JzXSrfuLfeXSv/rY1oI/4ZIhdQVg4qCQbJF/F3WRFDUTQU1FbJRF1dVSv3dK5aeQjDEImlCUYpEMI2QB7DxNu0xG2kNcWn6uJTDfFPYeIFKCnBC0o2hD+HWo2KTbspPP1r+Iu//Vdf33x99/XD10+KznlfUEsDBBQAAAAIAAAAIQAEp7TVaAEAANoGAAAeAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3k3My5qc29u7ZTZTsJAGIVfRcddCxQtAnXf930XEKfToR0tbW0HBGuN2yUXrq/JMzjUxIDGJr2QxIS5OMmc+XO+9r84DjAto0hkbNlATDmAlk0MRGCbEGHAASgXoY4we3NAGxAF1+W+ZiRC89BkQzmi1e55omNkwRwVc4ZOI9BGhIRNXanF2AjrFIihWJQDKiaKyi4JDiAVelyQLvDs/J2yb2gCoq09DTo6u7p7evv6B7hQOMI8Pjo4JMSG44mkODI6Nj7BrMmp6ZnZufmFxaXlldW19Q1mbW5t7+zu7R8cHh2n0unMSZZ5p1BCMs4pKjk71/K6wSzzwrJpoXhZKl851+5NM/+thWgh/hki41NWRVySDJotkM+yooaiaNivraJ8XV1VK7dsrlq5C8JA1NIko+QLERog90HibVbiNta+xwvJuvh4Q/xDkHgJyor/gqIN4Y+BVqMS0/4Rzv8a/uRt/9nTF09fPX3z9J2hM+4HUEsDBBQAAAAIAAAAIQDAVln/aAEAANoGAAAeAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3k4Mi5qc29u7ZTZToNAGIVfpY670pZqV9z3fd8ttQ4wwCgFhGltRYzbZS9cX7PP4BQT02ok4cImJuXiJHP4c76Z/+I4wLSMEpaQZQMu6wBSMRHggG1CEQEGQKkEdRHRfw4IAS7uuszXjIBJAZp0SMZa/VzAOhItKBNONnQShbaIccTUlXqMLSKdAC6cZBmgIqyo9JBmgKhCjwv4Iku/v1N6hxYgQh086Ozq7unt6x8YZMKRKPXY2NBwPJFMpTPcyOjY+AS1JqemZ2bn5hcWl5ZXVtfWN6i1ubW9s7u3f3B4dJzl+dxJnnqnUBAlJCsqPjvXCrpBLfPCskmxdFmuXDnX7k0r39ZGtBH/DJHzKasSKgsGyRfxZ1kRQ1E05NdWMbahrmrVWzpXq94FYYjE0gSj7AuJN0Hug8TbtMRtpH2PT6Qb4lNN8Q9B4gUoKf4LijWFPwZajYpN+8fNM7+GP3nbf/b0xdNXT988fafonPsBUEsDBBQAAAAIAAAAIQDtkDm0ZwEAANoGAAAeAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3k4OS5qc29u7ZTZTsJAGIVfBcddi4CyWfd933cBcTqdtqOlre1QwVrjdsmF62vyDA41MRBik15IYsJcnGTO/Dlf+18cBximbhMRmxbgMw6gZQMDHlgGRBhwAIo21BBmbw4IAT7uutzPjEBoARpsSCJq7V4gGkYmlCgv6RqNQAsRMmRoci3GQlijgA8nUxxQMJEVdklzACnQ44JsMcrO3yn7hhYgQh1Z0NnV3dPb1z8wyIWHIsyLxoZH4olkKj3Kj41PTE4xa3pmdm5+YXFpeWV1bX1jc4tZ2zu7e/sHh0fHJ6eZbDZ3lmfeORSQiCVZIReXakHTmWVcmRYt2tel8o1z69618t/aiDbinyFyPmVl45Kg03yRfJcV1WVZxX5tFYvW1VW1cs/mqpWHIAxETVXQS76QeAPkMUi8xUrcwmpTfKIuPtUQ/xQkXoCi7L+gWEP4c6DVKMSwmsKTv4a/eNt/9fTN03dPPzz9ZOic+wVQSwMEFAAAAAgAAAAhAPWQVBlnAQAA2gYAAB4AAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTkxLmpzb27tlNlOwkAYhV8Fx12LgCJL3fd93wXEaTttR0tbO0MFa43bJReur8kzONTEQIhNeiGJCXNxkjnz53ztf3EcYFqGjSVkEcBnHEDLJgI8ICYUEeAAlGyoi4i9OSAE+Ljrcj8zAqYFaLIhGWu1ewHrSLSgTHnZ0GkEEhHjIVNXajFERDoFfDiR5oCKsKKyS4oDogo9LsgWo+z8nbJvaAEi1JEFnV3dPb19/QODXHgowrxobHgkPppIptL82PjE5BSzpmdm5+YXFpeWV1bX1jc2t5i1vbO7t39weHR8cprJZnNneeadQ0GUkKyo+OJSK+gGs8wri9CifV0q3zi37l0r/62NaCP+GSLnU1Y2KgkGzRfxd1lRQ1E05NdWsWhdXVUr92yuWnkIwhCppQlGyRcSb4A8BoknrMQJ0prik3XxyYb4pyDxApQU/wXFGsKfA61GxSZpCk/9Gv7ibf/V0zdP3z398PSToXPuF1BLAwQUAAAACAAAACEAPaIZyIECAABGBQAAKAAAAGFzc2V0cy92ZXhib3RfdWkvdGV4dHVyZXMvZm9udC9wYW5lbC5wbmfrDPBz5+WS4mJgYOD19HAJYmBgdACyP3CwAclC3b3ZDAysvJ4ujiEVt97e3ct1yECk4aKf0lF5l/Z1srWMz+3W66+0EJFxkS71eGd7uL3aoD3ghO/2qPx1k6ZsPKfkwbRAhTFgEoOGJ8MUFQYvIYbHpvP0zT1z2Q/If3i93X1vRrnEkle/2Q7y1X3QdvywMcxs9iKFGwf561Q5mAImCvjwK9w4xbQgylGggYFlAQOHAwNTAAOLAgOjBgMTUEiEgZHDlIELxGB1ANJMCkCaUaCBCaSUEaxSFaRQCKjOgbNBlylj0joRdQYrRivGU5woRj4IYthc7864gGGGyAHJxtL9/jetWYCWsLEZWNfNFwCqk5A58OaHrTIHyHgUpyBbAJRgAYkzgVzIeMFXwNxRhWEX9xu9DSwOlxN8micyZMglWH9m8D+sESoJ0oJuGJK/HPD7K9cEpHcKSKsXdmeY8S8wV3/iKwB3DwH1RCqbxaErvBDqPBaQu0AqQDqRfLMC5MYFDBogX4mAPIXiFcJ2VAm7fFLjIMPNBN3k0zKt8wJ6sEKjgLJwASp7YM84RcSYQY+hYJaa50EmnIapAs2aBDTKEyimAhQCqtDgbGhT9DDiOWixJuXxhmcTnYPWMiInBExfwdMCWjizLOBVw+OHRgYb3sUhqTiDCSkhYos7SHhtuYgeLjfEGvrjPQ2ZFggD4Ry4qxeYO4JTIJI1Acy4HA5xUQBTwmcGp4LKz/Kn2YLf/mAUaKo/zt/Q1SLPoBjRMl+E055hn0NA0O6p76oZvLykgWGJXLiocjZMYnHwRC9zSBFmWuA6Aa/aq3dkjWxXPH2zOUMLWD4yeLr6uaxzSmgCAFBLAwQUAAAACAAAACEAYJAdBpMAAACUAAAAKQAAAGFzc2V0cy92ZXhib3RfdWkvdGV4dHVyZXMvZm9udC90b2dnbGUucG5n6wzwc+flkuJiYGDg9fRwCQLSUkAswsEGJCc76O4DUtGeLo4hFbeSExqY/v7i/5/ZKDmBca2O48aeqLZEZo1pF08JlZx205WK6O7w4inxvldydoNCwssH3+eLzdCbtiCiTccg950Uj4/p6Q+RTr5AhYvuKM1SZ9ulml+VGsFwunju+aunQk8BrWHwdPVzWeeU0AQAUEsDBBQAAAAIAAAAIQChAUn5egAAAHsAAAAqAAAAYXNzZXRzL3ZleGJvdF91aS90ZXh0dXJlcy9mb250L2N0cmxib3gucG5n6wzwc+flkuJiYGDg9fRwCQLSJkDMx8EGJBNm2isAKSdPF8eQilvJCQ1Mrr6b/ztLGiswz1iwo+fWhCMa86RezTv44UrBB55Ny91sTV4tDOTvrcq44ux83vnwqiTZMt/5D69ZsDKEnL56ji9O/CfQNAZPVz+XdU4JTQBQSwMEFAAAAAgAAAAhACOuUPiGAAAAhwAAACoAAABhc3NldHMvdmV4Ym90X3VpL3RleHR1cmVzL2ZvbnQvc2lkZXNlbC5wbmfrDPBz5+WS4mJgYOD19HAJAtIeQCzIwQYk63JeVQApP08Xx5CKW29vbOQ9oMDj6vje8TRbzsEJkVcDVVQynBydi+OruGPS3Xum3graHMGe0nxl/hl9BXuPBgZGJhYOAQWHhgQGJpYX5w5yHTr9WOI5a+CXn5bP7F3ygSYzeLr6uaxzSmgCAFBLAwQUAAAACAAAACEAGlGc4F4AAABhAAAAKAAAAGFzc2V0cy92ZXhib3RfdWkvdGV4dHVyZXMvZm9udC9iYWRnZS5wbmfrDPBz5+WS4mJgYOD19HAJAtIiQMzNwQYk6znXOgMpDU8Xx5CKW8kJDUyalWv/T0lgS3FYmajRFnTaYMfCxWx9LMwr5/GtnBvM0Cchv0G2gaUaqIfB09XPZZ1TQhMAUEsDBBQAAAAIAAAAIQDIYPD04gAAAP0AAAAoAAAAYXNzZXRzL3ZleGJvdF91aS90ZXh0dXJlcy9mb250L2NoaXBzLnBuZ+sM8HPn5ZLiYmBg4PX0cAkC0hlA7MTBBiR3a0/+CKSOeLo4hlTcentjI+8BAw4Wh/MT1fZ+v38+04jpaDLfS/Efk3XORP23eW83NXJZ3qpCBdMDjSwcAgoObEDcoHBwZtuSi2n+sg+6C+AyDQyMTCwcQjLTWRyeLwOKsQvBxAQUPAoUeO1E7/67spWNTaiHRUmGkwkmOSFUmm/JyuVKGgcPcPG6BaVYTBJiBIp7ACVTrorNvwqUWsrGrK0i4Sn40MOLQaWBgVOBESyTaCHfuSxvt6IprxDQPwyern4u65wSmgBQSwECFAMUAAAACAAAACEAXGHoHYsAAADUAAAAIAAAAAAAAAAAAAAAgAEAAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3NoaWZ0Lmpzb25QSwECFAMUAAAACAAAACEAch8ThGUAAABsAAAAHQAAAAAAAAAAAAAAgAHJAAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3VpLmpzb25QSwECFAMUAAAACAAAACEAewicVWYBAADaBgAAHwAAAAAAAAAAAAAAgAFpAQAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxMDAuanNvblBLAQIUAxQAAAAIAAAAIQD3kfczZwEAANoGAAAfAAAAAAAAAAAAAACAAQwDAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTEwNy5qc29uUEsBAhQDFAAAAAgAAAAhANr4fdxnAQAA2gYAAB8AAAAAAAAAAAAAAIABsAQAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTA5Lmpzb25QSwECFAMUAAAACAAAACEAEPvBlWYBAADaBgAAHwAAAAAAAAAAAAAAgAFUBgAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxMTguanNvblBLAQIUAxQAAAAIAAAAIQCO8FWnZgEAANQGAAAeAAAAAAAAAAAAAACAAfcHAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTEyLmpzb25QSwECFAMUAAAACAAAACEAh6+l2WkBAADgBgAAHwAAAAAAAAAAAAAAgAGZCQAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxMjUuanNvblBLAQIUAxQAAAAIAAAAIQDvCUXHaQEAAOAGAAAfAAAAAAAAAAAAAACAAT8LAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTEyNy5qc29uUEsBAhQDFAAAAAgAAAAhAHcmqqhoAQAA4AYAAB8AAAAAAAAAAAAAAIAB5QwAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTUwLmpzb25QSwECFAMUAAAACAAAACEADVLKeGkBAADgBgAAHwAAAAAAAAAAAAAAgAGKDgAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxNTcuanNvblBLAQIUAxQAAAAIAAAAIQAeRqMEaAEAAOAGAAAfAAAAAAAAAAAAAACAATAQAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTE1OS5qc29uUEsBAhQDFAAAAAgAAAAhAHVUGUhoAQAA4AYAAB8AAAAAAAAAAAAAAIAB1REAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTY4Lmpzb25QSwECFAMUAAAACAAAACEA4EVFwmgBAADgBgAAHwAAAAAAAAAAAAAAgAF6EwAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kxNzUuanNvblBLAQIUAxQAAAAIAAAAIQCI46XcaQEAAOAGAAAfAAAAAAAAAAAAAACAAR8VAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTE3Ny5qc29uUEsBAhQDFAAAAAgAAAAhAPbEwytoAQAA4AYAAB8AAAAAAAAAAAAAAIABxRYAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MTg4Lmpzb25QSwECFAMUAAAACAAAACEA26M2TWYBAADUBgAAHgAAAAAAAAAAAAAAgAFqGAAAYXNzZXRzL3ZleGJvdF91aS9mb250L3kyOC5qc29uUEsBAhQDFAAAAAgAAAAhAFj00UtmAQAA1AYAAB4AAAAAAAAAAAAAAIABDBoAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95MzEuanNvblBLAQIUAxQAAAAIAAAAIQAbJ4cXZwEAANgGAAAeAAAAAAAAAAAAAACAAa4bAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTMyLmpzb25QSwECFAMUAAAACAAAACEAzmb1pGcBAADaBgAAHgAAAAAAAAAAAAAAgAFRHQAAYXNzZXRzL3ZleGJvdF91aS9mb250L3k0Ni5qc29uUEsBAhQDFAAAAAgAAAAhAEFAYGFoAQAA2gYAAB4AAAAAAAAAAAAAAIAB9B4AAGFzc2V0cy92ZXhib3RfdWkvZm9udC95NTMuanNvblBLAQIUAxQAAAAIAAAAIQC92X6UZwEAANoGAAAeAAAAAAAAAAAAAACAAZggAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTU1Lmpzb25QSwECFAMUAAAACAAAACEAMj0WaWcBAADaBgAAHgAAAAAAAAAAAAAAgAE7IgAAYXNzZXRzL3ZleGJvdF91aS9mb250L3k2NC5qc29uUEsBAhQDFAAAAAgAAAAhAAkwyMNmAQAA2gYAAB4AAAAAAAAAAAAAAIAB3iMAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95NzEuanNvblBLAQIUAxQAAAAIAAAAIQAEp7TVaAEAANoGAAAeAAAAAAAAAAAAAACAAYAlAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTczLmpzb25QSwECFAMUAAAACAAAACEAwFZZ/2gBAADaBgAAHgAAAAAAAAAAAAAAgAEkJwAAYXNzZXRzL3ZleGJvdF91aS9mb250L3k4Mi5qc29uUEsBAhQDFAAAAAgAAAAhAO2QObRnAQAA2gYAAB4AAAAAAAAAAAAAAIAByCgAAGFzc2V0cy92ZXhib3RfdWkvZm9udC95ODkuanNvblBLAQIUAxQAAAAIAAAAIQD1kFQZZwEAANoGAAAeAAAAAAAAAAAAAACAAWsqAABhc3NldHMvdmV4Ym90X3VpL2ZvbnQveTkxLmpzb25QSwECFAMUAAAACAAAACEAPaIZyIECAABGBQAAKAAAAAAAAAAAAAAAgAEOLAAAYXNzZXRzL3ZleGJvdF91aS90ZXh0dXJlcy9mb250L3BhbmVsLnBuZ1BLAQIUAxQAAAAIAAAAIQBgkB0GkwAAAJQAAAApAAAAAAAAAAAAAACAAdUuAABhc3NldHMvdmV4Ym90X3VpL3RleHR1cmVzL2ZvbnQvdG9nZ2xlLnBuZ1BLAQIUAxQAAAAIAAAAIQChAUn5egAAAHsAAAAqAAAAAAAAAAAAAACAAa8vAABhc3NldHMvdmV4Ym90X3VpL3RleHR1cmVzL2ZvbnQvY3RybGJveC5wbmdQSwECFAMUAAAACAAAACEAI65Q+IYAAACHAAAAKgAAAAAAAAAAAAAAgAFxMAAAYXNzZXRzL3ZleGJvdF91aS90ZXh0dXJlcy9mb250L3NpZGVzZWwucG5nUEsBAhQDFAAAAAgAAAAhABpRnOBeAAAAYQAAACgAAAAAAAAAAAAAAIABPzEAAGFzc2V0cy92ZXhib3RfdWkvdGV4dHVyZXMvZm9udC9iYWRnZS5wbmdQSwECFAMUAAAACAAAACEAyGDw9OIAAAD9AAAAKAAAAAAAAAAAAAAAgAHjMQAAYXNzZXRzL3ZleGJvdF91aS90ZXh0dXJlcy9mb250L2NoaXBzLnBuZ1BLBQYAAAAAIgAiAGcKAAALMwAAAAA="
               );
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();

            try (ZipOutputStream out = new ZipOutputStream(bytes)) {
               put(out, "pack.mcmeta", packMeta().getBytes(StandardCharsets.UTF_8));

               ZipEntry e;
               try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(assets))) {
                  while ((e = in.getNextEntry()) != null) {
                     put(out, e.getName(), in.readAllBytes());
                  }
               }
            }

            byte[] var13 = bytes.toByteArray();
            StringBuilder var14 = new StringBuilder();

            for (byte b : MessageDigest.getInstance("SHA-1").digest(var13)) {
               var14.append(String.format("%02x", b));
            }

            zip = var13;
            sha1 = var14.toString();
            vexbot.VexBot.LOGGER.info("[VexBot] settings-menu pack built: {} bytes, sha1 {}", var13.length, sha1);
         } catch (Exception var12) {
            vexbot.VexBot.LOGGER
               .warn("[VexBot] could not build the settings-menu pack: {} - the menu still works, it just looks like an ordinary chest.", var12.toString());
            zip = new byte[0];
         }
      }
   }

   public static String sha1() {
      buildOnce();
      return sha1;
   }

   public static void register() {
      PackHttp.route("/vexbot-ui/", name -> {
         buildOnce();
         return sha1 != null && (sha1 + ".zip").equals(name) && zip != null && zip.length > 0 ? zip : null;
      });
   }

   public static boolean needsOffer(class_3222 viewer) {
      if (viewer != null && !BotIdentity.isBot(viewer)) {
         UUID id = viewer.method_5667();
         return !LOADED.contains(id) && !OFFERED.containsKey(id);
      } else {
         return false;
      }
   }

   public static String urlFor(class_3222 viewer) {
      buildOnce();
      return sha1 == null ? null : PackHttp.urlFor(viewer, "/vexbot-ui/", sha1 + ".zip", VoiceLines.packAddress());
   }

   public static void offer(class_3222 viewer) {
      if (viewer != null && !BotIdentity.isBot(viewer)) {
         buildOnce();
         if (sha1 != null && zip != null && zip.length != 0) {
            if (!sha1.equals(OFFERED.get(viewer.method_5667()))) {
               MinecraftServer server = viewer.method_51469().method_8503();
               if (server != null) {
                  PackHttp.install(server);
                  String url = PackHttp.urlFor(viewer, "/vexbot-ui/", sha1 + ".zip", VoiceLines.packAddress());
                  if (url != null) {
                     OFFERED.put(viewer.method_5667(), sha1);
                     viewer.field_13987
                        .method_14364(
                           new class_2720(
                              PACK_ID,
                              url,
                              sha1,
                              false,
                              Optional.of(VexText.literal("VexBot: draws the settings menu. Decline and it still works, as a plain chest."))
                           )
                        );
                  }
               }
            }
         }
      }
   }

   public static void onPackStatus(UUID packId, class_3222 player, String action) {
      if (player != null && PACK_ID.equals(packId) && action != null) {
         if (!"ACCEPTED".equals(action) && !"DOWNLOADED".equals(action)) {
            boolean applied = "SUCCESSFULLY_LOADED".equals(action);
            if (applied) {
               LOADED.add(player.method_5667());
            } else {
               LOADED.remove(player.method_5667());
               OFFERED.remove(player.method_5667());
               say(player, action);
            }

            try {
               SettingsMenu.onPackResolved(player, applied);
            } catch (Throwable var5) {
               vexbot.VexBot.LOGGER.debug("[VexBot] could not open the settings menu: {}", var5.toString());
            }
         }
      }
   }

   private static void say(class_3222 player, String action) {
      String why = switch (action) {
         case "DECLINED" -> "your client said no to it. If you never saw a prompt, your client is set to refuse them: Options > Online > Server Resource Packs, set to Prompt or Enabled";
         case "FAILED_DOWNLOAD" -> "it could not be downloaded from " + urlFor(player) + " - that address has to be reachable from your machine";
         case "INVALID_URL" -> "your client could not use the address " + urlFor(player);
         case "FAILED_RELOAD" -> "your client could not load it";
         case "DISCARDED" -> "your client dropped it";
         default -> "your client answered " + action;
      };
      player.method_64398(
         VexText.literal(
            player,
            "§e[VexBot] §7The drawn settings screen needs a small resource pack and "
               + why
               + ". §8Showing the plain menu instead; run §f/vexbot settings§8 again to retry."
         )
      );
   }

   public static boolean hasPack(class_3222 viewer) {
      return viewer != null && LOADED.contains(viewer.method_5667());
   }

   public static void serverTick(MinecraftServer server) {
      if (server.method_3780() % 20 == 0) {
         if (!OFFERED.isEmpty() || !LOADED.isEmpty()) {
            OFFERED.keySet().removeIf(id -> {
               boolean gone = server.method_3760().method_14602(id) == null;
               if (gone) {
                  SettingsMenu.forget(id);
               }

               return gone;
            });
            LOADED.removeIf(id -> server.method_3760().method_14602(id) == null);
         }
      }
   }

   public static void forget(UUID id) {
      if (id != null) {
         OFFERED.remove(id);
         LOADED.remove(id);
         SettingsMenu.forget(id);
      }
   }
}
