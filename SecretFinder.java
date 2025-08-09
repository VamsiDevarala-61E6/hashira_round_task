import java.io.*;
import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SecretFinder {
    
    public static void main(String[] args) {
        try {
            String inputFile = "testcases.json";
            
            // Check if custom input file is provided
            if (args.length > 0) {
                inputFile = args[0];
            }
            
            // Check if input file exists
            File file = new File(inputFile);
            if (!file.exists()) {
                System.err.println("Input file '" + inputFile + "' not found!");
                System.out.println("Please make sure 'testcases.json' exists in the current directory.");
                return;
            }
            
            // Read and solve test cases from the input file
            solveTestCasesFromFile(inputFile);
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    // Solve test cases from input file
    public static void solveTestCasesFromFile(String filename) {
        try {
            String jsonContent = readFile(filename);
            
            // Check if it's an array of test cases or single test case
            jsonContent = jsonContent.trim();
            if (jsonContent.startsWith("[")) {
                // Multiple test cases
                parseAndSolveMultipleTestCases(jsonContent);
            } else {
                // Single test case
                System.out.println("Solving single test case from " + filename + ":");
                System.out.println("===============================");
                TestCase testCase = parseJSON(jsonContent);
                displayAndSolveTestCase(testCase);
            }
        } catch (Exception e) {
            System.err.println("Error reading test cases from " + filename + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Parse and solve multiple test cases from JSON array
    public static void parseAndSolveMultipleTestCases(String jsonContent) {
        try {
            String[] testCaseStrings = splitJsonArray(jsonContent);
            
            for (int i = 0; i < testCaseStrings.length; i++) {
                System.out.println("Solving Test Case " + (i + 1) + ":");
                System.out.println("===============================");
                
                TestCase testCase = parseJSON(testCaseStrings[i]);
                displayAndSolveTestCase(testCase);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    // Display test case info and solve
    public static void displayAndSolveTestCase(TestCase testCase) {
        System.out.println("n (number of roots): " + testCase.n);
        System.out.println("k (minimum roots needed): " + testCase.k);
        System.out.println("Polynomial degree: " + (testCase.k - 1));
        
        // Display decoded points
        for (Point point : testCase.points) {
            System.out.println("Point: x=" + point.x + ", decoded_y=" + point.y);
        }
        
        // Find the secret using Lagrange interpolation
        BigInteger secret = findSecret(testCase.points, testCase.k);
        
        System.out.println("\nSecret (constant term c): " + secret);
        System.out.println("===============================\n");
    }
    
    // Simple method to split JSON array into individual objects
    public static String[] splitJsonArray(String jsonArray) {
        List<String> testCases = new ArrayList<>();
        
        // Remove outer brackets
        String content = jsonArray.trim();
        if (content.startsWith("[")) content = content.substring(1);
        if (content.endsWith("]")) content = content.substring(0, content.length() - 1);
        
        int braceCount = 0;
        int start = 0;
        boolean inString = false;
        char prevChar = ' ';
        
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            
            if (c == '"' && prevChar != '\\') {
                inString = !inString;
            } else if (!inString) {
                if (c == '{') {
                    braceCount++;
                } else if (c == '}') {
                    braceCount--;
                    if (braceCount == 0) {
                        // Found complete test case
                        String testCase = content.substring(start, i + 1).trim();
                        if (!testCase.isEmpty()) {
                            testCases.add(testCase);
                        }
                        // Skip comma and whitespace
                        while (i + 1 < content.length() && 
                               (content.charAt(i + 1) == ',' || 
                                Character.isWhitespace(content.charAt(i + 1)))) {
                            i++;
                        }
                        start = i + 1;
                    }
                }
            }
            prevChar = c;
        }
        
        return testCases.toArray(new String[0]);
    }
    
    // Simple JSON parser for our specific format
    public static TestCase parseJSON(String json) {
        TestCase testCase = new TestCase();
        
        // Extract n and k
        Pattern nPattern = Pattern.compile("\"n\"\\s*:\\s*(\\d+)");
        Pattern kPattern = Pattern.compile("\"k\"\\s*:\\s*(\\d+)");
        
        Matcher nMatcher = nPattern.matcher(json);
        Matcher kMatcher = kPattern.matcher(json);
        
        if (nMatcher.find()) testCase.n = Integer.parseInt(nMatcher.group(1));
        if (kMatcher.find()) testCase.k = Integer.parseInt(kMatcher.group(1));
        
        // Extract points - pattern to match: "x": { "base": "b", "value": "v" }
        Pattern pointPattern = Pattern.compile("\"(\\d+)\"\\s*:\\s*\\{\\s*\"base\"\\s*:\\s*\"(\\d+)\"\\s*,\\s*\"value\"\\s*:\\s*\"([^\"]+)\"");
        Matcher pointMatcher = pointPattern.matcher(json);
        
        while (pointMatcher.find()) {
            long x = Long.parseLong(pointMatcher.group(1));
            int base = Integer.parseInt(pointMatcher.group(2));
            String value = pointMatcher.group(3);
            
            // Decode y value
            BigInteger y = new BigInteger(value, base);
            testCase.points.add(new Point(x, y));
        }
        
        // Sort points by x value
        testCase.points.sort(Comparator.comparingLong(p -> p.x));
        
        return testCase;
    }
    
    // Read file content
    public static String readFile(String filename) throws IOException {
        StringBuilder content = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
        }
        return content.toString();
    }
    
    // Find the secret using Lagrange interpolation
    public static BigInteger findSecret(List<Point> points, int k) {
        // Use first k points
        List<Point> selectedPoints = points.subList(0, Math.min(k, points.size()));
        
        // Calculate P(0) using Lagrange interpolation
        BigInteger secret = BigInteger.ZERO;
        
        for (int i = 0; i < selectedPoints.size(); i++) {
            Point pi = selectedPoints.get(i);
            Fraction li0 = lagrangeBasisAt0(selectedPoints, i);
            
            // secret += yi * Li(0)
            BigInteger term = pi.y.multiply(li0.numerator).divide(li0.denominator);
            secret = secret.add(term);
        }
        
        return secret;
    }
    
    // Calculate Lagrange basis polynomial Li(0)
    public static Fraction lagrangeBasisAt0(List<Point> points, int i) {
        BigInteger numerator = BigInteger.ONE;
        BigInteger denominator = BigInteger.ONE;
        
        Point pi = points.get(i);
        
        for (int j = 0; j < points.size(); j++) {
            if (i != j) {
                Point pj = points.get(j);
                // numerator *= (0 - xj) = -xj
                numerator = numerator.multiply(BigInteger.valueOf(-pj.x));
                // denominator *= (xi - xj)
                denominator = denominator.multiply(BigInteger.valueOf(pi.x - pj.x));
            }
        }
        
        return new Fraction(numerator, denominator);
    }
}

class TestCase {
    int n;
    int k;
    List<Point> points = new ArrayList<>();
}

class Point {
    long x;
    BigInteger y;
    
    Point(long x, BigInteger y) {
        this.x = x;
        this.y = y;
    }
    
    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }
}

class Fraction {
    BigInteger numerator;
    BigInteger denominator;
    
    Fraction(BigInteger numerator, BigInteger denominator) {
        // Reduce fraction by GCD
        BigInteger gcd = numerator.gcd(denominator);
        this.numerator = numerator.divide(gcd);
        this.denominator = denominator.divide(gcd);
        
        // Keep denominator positive
        if (this.denominator.compareTo(BigInteger.ZERO) < 0) {
            this.numerator = this.numerator.negate();
            this.denominator = this.denominator.negate();
        }
    }
}