import os
import pandas as pd
import matplotlib.pyplot as plt

os.makedirs("wykresy", exist_ok=True)

# Spójne style dla każdego algorytmu (różne kolory, kształty punktów i rodzaje linii)
STYLE = {
    "Wiekszosciowy": {
        "color": "#1f77b4", "linestyle": "-", "marker": "o", "label": "Większościowy"
    },
    "Sredniej Wazonej": {
        "color": "#ff7f0e", "linestyle": "-.", "marker": "s", "label": "Średniej ważonej"
    },
    "Wygladzajacy": {
        "color": "#2ca02c", "linestyle": "--", "marker": "^", "label": "Wygładzający"
    },
}


def rysuj_przebieg(df, lista_alg, tytul, nazwa_pliku):
    plt.figure(figsize=(11, 5.5))

    # Sygnał wzorcowy jako tło
    plt.plot(
        df["Krok"], df["Wzorzec"],
        label="Wzorzec", color="black", linestyle="-", linewidth=2.2, alpha=0.6, zorder=1
    )

    for alg in lista_alg:
        if alg in df.columns and not df[alg].isna().all():
            s = STYLE.get(alg, {"color": None, "linestyle": "-", "marker": "o", "label": alg})
            plt.plot(
                df["Krok"], df[alg],
                label=s["label"],
                color=s["color"],
                linestyle=s["linestyle"],
                marker=s["marker"],
                markersize=3.5,
                linewidth=1.5,
                alpha=0.85
            )

    plt.title(tytul, fontsize=13, pad=10)
    plt.xlabel("Krok symulacji (t)", fontsize=11)
    plt.ylabel("Wartość sygnału", fontsize=11)
    plt.legend(frameon=True, facecolor="white", framealpha=0.9)
    plt.grid(True, linestyle=":", alpha=0.6)
    plt.tight_layout()
    plt.savefig(f"wykresy/{nazwa_pliku}", dpi=300, bbox_inches="tight")
    plt.close()


def rysuj_bledy(df, lista_alg, tytul, nazwa_pliku):
    plt.figure(figsize=(11, 5.5))

    for alg in lista_alg:
        if alg in df.columns and not df[alg].isna().all():
            s = STYLE.get(alg, {"color": None, "linestyle": "-", "marker": "o", "label": alg})
            blad = (df[alg] - df["Wzorzec"]).abs()
            plt.plot(
                df["Krok"], blad,
                label=s["label"],
                color=s["color"],
                linestyle=s["linestyle"],
                marker=s["marker"],
                markersize=3.5,
                linewidth=1.5,
                alpha=0.85
            )

    plt.title(tytul, fontsize=13, pad=10)
    plt.xlabel("Krok symulacji (t)", fontsize=11)
    plt.ylabel("Błąd bezwzględny |wynik - wzorzec|", fontsize=11)
    plt.legend(frameon=True, facecolor="white", framealpha=0.9)
    plt.grid(True, linestyle=":", alpha=0.6)
    plt.tight_layout()
    plt.savefig(f"wykresy/{nazwa_pliku}", dpi=300, bbox_inches="tight")
    plt.close()


# =========================================================
# CZĘŚĆ 1: WYKRESY PRZEBIEGÓW I BŁĘDÓW (scenariusz1_przebieg.csv)
# =========================================================
df_przebieg = pd.read_csv("wyniki/scenariusz1_przebieg.csv")

# 1. Oddzielne wykresy dla każdego algorytmu
rysuj_przebieg(df_przebieg, ["Wiekszosciowy"],
               "Algorytm większościowy vs sygnał wzorcowy",
               "1a_przebieg_wiekszosciowy.png")

rysuj_przebieg(df_przebieg, ["Sredniej Wazonej"],
               "Algorytm średniej ważonej vs sygnał wzorcowy",
               "1b_przebieg_srednia_wazona.png")

rysuj_przebieg(df_przebieg, ["Wygladzajacy"],
               "Algorytm wygładzający vs sygnał wzorcowy",
               "1c_przebieg_wygladzajacy.png")

# 2. Porównanie: Większościowy i Wygładzający (czytelna skala bez spadku do -200)
rysuj_przebieg(df_przebieg, ["Wiekszosciowy", "Wygladzajacy"],
               "Porównanie: algorytm większościowy i wygładzający",
               "2a_porownanie_wiekszosciowy_wygladzajacy.png")

rysuj_bledy(df_przebieg, ["Wiekszosciowy", "Wygladzajacy"],
            "Błąd bezwzględny w czasie: większościowy i wygładzający",
            "2b_bledy_wiekszosciowy_wygladzajacy.png")

# 3. Porównanie wszystkich 3 algorytmów
wszystkie = ["Wiekszosciowy", "Sredniej Wazonej", "Wygladzajacy"]

rysuj_przebieg(df_przebieg, wszystkie,
               "Porównanie wszystkich algorytmów z sygnałem wzorcowym",
               "3a_porownanie_wszystkie_3.png")

rysuj_bledy(df_przebieg, wszystkie,
            "Błąd bezwzględny w czasie: wszystkie algorytmy",
            "3b_bledy_wszystkie_3.png")


# =========================================================
# CZĘŚĆ 2: METRYKI ZBIORCZE (wyniki_zbiorcze.csv)
# =========================================================
df_wyniki = pd.read_csv("wyniki/wyniki_zbiorcze.csv")

print("\n=== TABELA PODSUMOWUJĄCA Z JAVY ===")
print(df_wyniki.to_string(index=False))

scenariusz = df_wyniki["Scenariusz"].iloc[0]
df_s = df_wyniki[df_wyniki["Scenariusz"] == scenariusz]

fig, axes = plt.subplots(2, 2, figsize=(12, 8))
fig.suptitle(f"Porównanie metryk algorytmów – {scenariusz}", fontsize=14)
kolory = ["#1f77b4", "#ff7f0e", "#2ca02c"]

metryki = [
    (axes[0, 0], "MSE", "Błąd średniokwadratowy (MSE)", "MSE", "{:.4f}"),
    (axes[0, 1], "MAXE", "Maksymalny błąd bezwzględny (MAXE)", "MAXE", "{:.2f}"),
    (axes[1, 0], "Dostepnosc_proc", "Dostępność algorytmu (%)", "Dostępność [%]", "{:.1f}%"),
    (axes[1, 1], "Czas_us", "Czas wykonania symulacji (µs)", "Czas [µs]", "{:.1f}"),
]

for ax, kolumna, tytul, os_y, fmt in metryki:
    slupki = ax.bar(df_s["Algorytm"], df_s[kolumna], color=kolory)
    ax.set_title(tytul)
    ax.set_ylabel(os_y)
    ax.grid(axis="y", linestyle=":", alpha=0.6)
    if kolumna == "Dostepnosc_proc":
        ax.set_ylim(0, 115)
    # Podpisy wartości nad słupkami dla lepszej czytelności
    for s in slupki:
        wysokosc = s.get_height()
        ax.annotate(fmt.format(wysokosc),
                    xy=(s.get_x() + s.get_width() / 2, wysokosc),
                    xytext=(0, 3), textcoords="offset points",
                    ha="center", va="bottom", fontsize=9)

plt.tight_layout()
plt.savefig("wykresy/4_porownanie_metryk.png", dpi=300, bbox_inches="tight")
plt.close()

print("\nGotowe! Wszystkie wykresy zapisano w folderze 'wykresy/'.")