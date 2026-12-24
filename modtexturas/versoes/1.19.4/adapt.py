import glob, re, sys
PKG = "com.modtexturas"
for f in glob.glob("src/main/java/**/*.java", recursive=True):
    s = open(f, encoding="utf-8").read(); o = s
    s = s.replace("net.minecraft.client.gui.GuiGraphics", PKG + ".GuiGraphics")
    # render(GuiGraphics...) vira o render da 1.19.4 (PoseStack) e chama o de sempre
    s = re.sub(r"public void render\(GuiGraphics (\w+), int (\w+), int (\w+), float (\w+)\) \{",
               lambda m: "public void render(com.mojang.blaze3d.vertex.PoseStack ps__, int %s, int %s, float %s) { render(new GuiGraphics(ps__), %s, %s, %s); }\n    public void render(GuiGraphics %s, int %s, int %s, float %s) {" % (m.group(2), m.group(3), m.group(4), m.group(2), m.group(3), m.group(4), m.group(1), m.group(2), m.group(3), m.group(4)), s)
    s = re.sub(r"super\.render\((\w+),", r"super.render(\1.ps,", s)
    s = re.sub(r"(\w+)\.render\(g, ", r"\1.render(g.ps, ", s)
    s = s.replace("ParticleTypes.CHERRY_LEAVES", "ParticleTypes.CRIT")
    s = re.sub(r"renderBackground\((\w+)\)", r"renderBackground(\1.ps)", s)
    s = re.sub(r"HudRenderCallback\.EVENT\.register\(\(g, dt\) -> ([\w.]+)\(g\)\)", r"HudRenderCallback.EVENT.register((g, dt) -> \1(new GuiGraphics(g)))", s)
    if s != o:
        open(f, "w", encoding="utf-8").write(s)
        print("adaptado", f)
