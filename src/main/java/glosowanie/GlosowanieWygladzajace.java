package glosowanie;

/**
 * Klasa implementująca działanie algorytmu wygładzającego (Smoothing Voter).
 */
public class GlosowanieWygladzajace implements AlgorytmGlosujacy {

    private final double progTolerancji;   // Próg głosowania większościowego delta (np. 0.5)
    private final double progWygladzania;  // Próg wygładzania b (np. 1.0)
    private Double poprzedniWynik;         // Pamięć poprzedniego poprawnego wyniku X

    /**
     * Konstruktor klasy GlosowanieWygladzajace.
     *
     * @param progTolerancji  maksymalna dopuszczalna różnica w głosowaniu większościowym (delta)
     * @param progWygladzania maksymalna dopuszczalna różnica od poprzedniego wyniku (b)
     */
    public GlosowanieWygladzajace(double progTolerancji, double progWygladzania) {
        this.progTolerancji = progTolerancji;
        this.progWygladzania = progWygladzania;
        this.poprzedniWynik = null;
    }

    @Override
    public String pobierzNazwe() {
        return String.format("Algorytm wygładzający (delta = %.2f, b = %.2f)", progTolerancji, progWygladzania);
    }

    @Override
    public WynikGlosowania glosuj(double[] odczyty) {
        // Sprawdzamy, czy dostaliśmy dokładnie 3 odczyty
        if (odczyty == null || odczyty.length != 3) {
            return WynikGlosowania.brakZgody();
        }

        double x1 = odczyty[0];
        double x2 = odczyty[1];
        double x3 = odczyty[2];

        // KROK 1: Głosowanie większościowe (2 z 3) w progu tolerancji delta
        double roznica12 = Math.abs(x1 - x2);
        double roznica13 = Math.abs(x1 - x3);
        double roznica23 = Math.abs(x2 - x3);

        boolean zgodne12 = roznica12 <= progTolerancji;
        boolean zgodne13 = roznica13 <= progTolerancji;
        boolean zgodne23 = roznica23 <= progTolerancji;

        Double wynikWiekszosciowy = null;

        if (zgodne12 && zgodne13 && zgodne23) {
            // Wszystkie 3 kanały zgodne
            wynikWiekszosciowy = (x1 + x2 + x3) / 3.0;
        } else {
            // Wybieramy zgodną parę o najmniejszej różnicy między odczytami
            double minRoznica = Double.MAX_VALUE;
            if (zgodne12 && roznica12 < minRoznica) {
                minRoznica = roznica12;
                wynikWiekszosciowy = (x1 + x2) / 2.0;
            }
            if (zgodne13 && roznica13 < minRoznica) {
                minRoznica = roznica13;
                wynikWiekszosciowy = (x1 + x3) / 2.0;
            }
            if (zgodne23 && roznica23 < minRoznica) {
                minRoznica = roznica23;
                wynikWiekszosciowy = (x2 + x3) / 2.0;
            }
        }

        // Jeśli większość istnieje -> aktualizujemy pamięć X i zwracamy wynik
        if (wynikWiekszosciowy != null) {
            poprzedniWynik = wynikWiekszosciowy;
            return WynikGlosowania.sukces(wynikWiekszosciowy);
        }

        // KROK 2: Brak większości -> mechanizm wygładzania
        // Jeśli nie mamy jeszcze żadnego poprawnego wyniku z przeszłości (np. w kroku 0), zgłaszamy błąd
        if (poprzedniWynik == null) {
            return WynikGlosowania.brakZgody();
        }

        // Szukamy odczytu xk najbliższego poprzedniemu wynikowi X
        double d1 = Math.abs(x1 - poprzedniWynik);
        double d2 = Math.abs(x2 - poprzedniWynik);
        double d3 = Math.abs(x3 - poprzedniWynik);

        double xk = x1;
        double minOdleglosc = d1;

        if (d2 < minOdleglosc) {
            minOdleglosc = d2;
            xk = x2;
        }
        if (d3 < minOdleglosc) {
            minOdleglosc = d3;
            xk = x3;
        }

        // KROK 3: Sprawdzamy, czy |xk - X| <= b
        if (minOdleglosc <= progWygladzania) {
            poprzedniWynik = xk; // Aktualizujemy pamięć X
            return WynikGlosowania.sukces(xk);
        }

        // Brak zgodności i przekroczony próg b -> zgłaszamy błąd (pamięć X pozostaje bez zmian)
        return WynikGlosowania.brakZgody();
    }

    /**
     * Resetuje pamięć poprzedniego wyniku X (przydatne przed rozpoczęciem nowego scenariusza).
     */
    public void resetuj() {
        this.poprzedniWynik = null;
    }
}