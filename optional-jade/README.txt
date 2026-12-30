OPTIONAL: Jade support (the vending machine shows its flavor).

1) Add to the MDK's build.gradle (inside the blocks that already exist):

   repositories {
       maven { url "https://cursemaven.com"; content { includeGroup "curse.maven" } }
   }
   dependencies {
       compileOnly fg.deobf("curse.maven:jade-324717:6106101")
       runtimeOnly fg.deobf("curse.maven:jade-324717:6106101")
   }

2) Copy GoralkiJadePlugin.java into  src/main/java/com/goralki/mod/compat/  (create the folder).
3) gradlew build

Without these steps the mod builds and works normally, just without Jade support.
