#!/usr/bin/env bash
# Exercise renderer-loss cleanup against small Android view stubs.
set -euo pipefail
cd "$(dirname "$0")/.."
TC="${TOOLCHAIN:-$HOME/toolchain}"
JAVA="${JAVA_HOME:-$TC/venv/lib/python3.11/site-packages/jdk4py/java-runtime}/bin/java"
ANDROID="${ANDROID_JAR:-$TC/android-platforms/android-35/android.jar}"
TOOLS="${TOOLSJAR:-$TC/npm/dataslope-tools-jar-1.0.0/tools.jar}"
DIR="$(mktemp -d)"; trap 'rm -rf "$DIR"' EXIT
mkdir -p "$DIR/src/android/view" "$DIR/src/android/webkit"
cat > "$DIR/src/android/view/ViewParent.java" <<'EOF'
package android.view; public interface ViewParent {}
EOF
cat > "$DIR/src/android/view/View.java" <<'EOF'
package android.view;
public class View {
    private ViewParent parent;
    public ViewParent getParent(){return parent;}
    public void setParent(ViewParent parent){this.parent=parent;}
}
EOF
cat > "$DIR/src/android/view/ViewGroup.java" <<'EOF'
package android.view;
public class ViewGroup extends View implements ViewParent {
    public View removed;
    public void removeView(View child){removed=child;child.setParent(null);}
}
EOF
cat > "$DIR/src/android/webkit/WebView.java" <<'EOF'
package android.webkit;
public class WebView extends android.view.View {
    public int destroys;
    public void destroy(){destroys++;}
}
EOF
mkdir -p "$DIR/out"
"$JAVA" -Dsun.boot.class.path="$ANDROID" -cp "$TOOLS" com.sun.tools.javac.Main -source 8 -target 8 -bootclasspath "$ANDROID" -d "$DIR/out" $(find "$DIR/src" -name '*.java') app/src/main/java/com/gt30pro/launcher/WebViewRecovery.java tests/WebViewRecoveryTest.java
"$JAVA" -cp "$DIR/out" com.gt30pro.launcher.WebViewRecoveryTest