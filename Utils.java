/**
 * Utilities for Java, 
 * 
 * Originally adds extra functions that java.lang.Math doesnt have
 * Now holds other useful static functions as well
 * 
 * @author Denny Ung
 * @version Version 1.2.0 (September 19th 2025)
 */
public class Utils  
{
    /**
     * Maps a value from one range to another.
     * @param x the value to map
     * @param inMin the minimum of the input range
     * @param inMax the maximum of the input range
     *  
     * @param outMin the minimum of the output range
     * @param outMax the maximum of the output range
     * @return the mapped value in the output range 
     */
    
    public static float map(float x, float inMin, float inMax, float outMin, float outMax) {
        return (x - inMin) * (outMax - outMin) / (inMax - inMin) + outMin;
    }
    
    /**
     * Clamps a value between a minimum and maximum.
     * @param value the value to clamp
     * @param min the minimum value
     * @param max the maximum value
     * @return the clamped value
     */
    public static float clamp(float value, float min, float max)
    {
        return Math.max(min, Math.min(value, max));
    }

    /**
     * Clamps a value between a minimum and maximum.
     * @param value the value to clamp
     * @param min the minimum value
     * @param max the maximum value
     * @return the clamped value
     */
    public static double clamp(double value, double min, double max)
    {
        return Math.max(min, Math.min(value, max));
    }

    /**
     * Clamps a value between a minimum and maximum.
     * @param value the value to clamp
     * @param min the minimum value
     * @param max the maximum value
     * @return the clamped value
     */
    public static int clamp(int value, int min, int max)
    {
        return Math.max(min, Math.min(value, max));
    }


    /**
     * Parses a comma-separated string into an array of floats.
     * @param s the input string
     * @param expectedLength the expected number of float values
     * @return an array of floats parsed from the string, or {0,0,0,0} if parsing fails
     */
    public static float[] parseIncomingWebSocket(String s){
        if (s == null || s.isEmpty()) return new float[0];
        String[] parts = s.split("\\s*,\\s*");
        float[] a = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                a[i] = Float.parseFloat(parts[i]);
            } catch (NumberFormatException e) {
                a[i] = 0f; // or consider throwing, or returning null/empty
            }
        }
        return a;
    }


    /**
     * Swaps two elements in an integer array.
     * @param a the array
     * @param i the first index
     * @param j the second index
     */
    public static void swapInt(int[] a,int i,int j){ 
        int t=a[i]; 
        a[i]=a[j]; 
        a[j]=t; 
    }


    /**
     * Swaps two elements in a float array.
     * @param a the array
     * @param i the first index
     * @param j the second index
     */
    public static void swapFloat(float[] a,int i,int j){ 
        float t=a[i]; 
        a[i]=a[j]; 
        a[j]=t; 
    }
}
