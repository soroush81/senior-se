import java.io.InputStream;

/**
 * Day 4: class loading.
 * 1) Lazy initialization: static initializers run on first active use, not at load time.
 * 2) Class identity = (binary name, defining loader): the same bytes loaded by two loaders are two classes.
 */
public class LoaderDemo {

    static class Config {
        static { System.out.println("  Config.<clinit> runs now"); }
        static final String NAME = "compile-time constant";   // constant variable: no initialization (JLS 12.4.1)
        static String region = "eu-west";                     // getstatic: triggers initialization
    }

    public static class Plugin {
        @Override public String toString() { return "Plugin loaded by " + getClass().getClassLoader(); }
    }

    /** Child-first loader that defines Plugin itself instead of delegating to its parent. */
    static class IsolatingLoader extends ClassLoader {
        IsolatingLoader(ClassLoader parent) { super("isolating", parent); }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (!name.equals("LoaderDemo$Plugin")) {
                return super.loadClass(name, resolve);           // normal parent delegation
            }
            synchronized (getClassLoadingLock(name)) {
                Class<?> c = findLoadedClass(name);
                if (c == null) {
                    try (InputStream in = getParent().getResourceAsStream("LoaderDemo$Plugin.class")) {
                        byte[] bytes = in.readAllBytes();
                        c = defineClass(name, bytes, 0, bytes.length);
                    } catch (Exception e) {
                        throw new ClassNotFoundException(name, e);
                    }
                }
                return c;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("1) reading a compile-time constant:");
        System.out.println("  " + Config.NAME);
        System.out.println("2) reading a non-constant static field:");
        System.out.println("  " + Config.region);

        System.out.println("3) loader hierarchy:");
        ClassLoader app = LoaderDemo.class.getClassLoader();
        System.out.println("  LoaderDemo -> " + app);
        System.out.println("  parent     -> " + app.getParent());
        System.out.println("  String     -> " + String.class.getClassLoader() + " (null = bootstrap)");

        System.out.println("4) same bytes, two loaders:");
        Class<?> a = Plugin.class;
        Class<?> b = new IsolatingLoader(app).loadClass("LoaderDemo$Plugin");
        System.out.println("  same name? " + a.getName().equals(b.getName()) + ", same class? " + (a == b));
        Object other = b.getDeclaredConstructor().newInstance();
        System.out.println("  " + other);
        try {
            Plugin p = (Plugin) other;
            System.out.println("  cast ok " + p);
        } catch (ClassCastException e) {
            System.out.println("  ClassCastException: " + e.getMessage());
        }
    }
}
