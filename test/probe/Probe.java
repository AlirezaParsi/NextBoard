public class Probe {
    public static void main(String[] a) throws Exception {
        System.load(a[0]);
        Thread.sleep(300);
        boolean on = false;
        for (Thread t : Thread.getAllStackTraces().keySet()) on |= t.getName().equals("nextboard");
        System.out.println(on ? "the panel's thread runs" : "THE PANEL DID NOT START");
        System.exit(on ? 0 : 1);
    }
}
