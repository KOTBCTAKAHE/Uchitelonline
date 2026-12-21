package tm.uchitel;

final class Versions {
    static boolean newer(String tag,String installed) {
        if(!tag.matches("v[0-9]{1,6}\\.[0-9]{1,6}\\.[0-9]{1,6}"))
            throw new IllegalArgumentException("Invalid release");
        String[] parts=tag.substring(1).split("\\.");
        String[] base=installed.split("\\.");
        for(int i=0;i<3;i++) {
            int diff=Integer.parseInt(parts[i])-Integer.parseInt(base[i]);
            if(diff!=0) return diff>0;
        }
        return false;
    }
}
