# O Glance sabe de quem é cada widget da tela inicial pelo nome da classe. Sem isto o R8 funde os três numa classe só,
# e um desenho que chega é pintado nos três.
-keep class * extends androidx.glance.appwidget.GlanceAppWidget
