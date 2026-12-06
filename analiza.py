import os
import numpy as np
import pandas as pd
import matplotlib.pyplot as plt

os.makedirs("wykresy", exist_ok=True)

# Spójne style dla każdego algorytmu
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

# Lista scenariuszy zgodna z plikId i nazwaScenariusza w Main.java
SCENARIUSZE = [
    ("scenariusz1", "Scenariusz 1 - Szum"),
    ("scenariusz2", "Scenariusz 2 - Bledy grube"),
    ("scenariusz3", "Scenariusz 3 - Awaria"),
    ("scenariusz4", "Scenariusz 4 - Awaria i bledy"),
]


def rysuj_przebieg(df, lista_alg, tytul, sciezka_wyjsciowa):
    plt.figure(figsize=(11, 5.5))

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
    plt.savefig(sciezka_wyjsciowa, dpi=300, bbox_inches="tight")
    plt.close()


def rysuj_bledy(df, lista_alg, tytul, sciezka_wyjsciowa):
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
    plt.savefig(sciezka_wyjsciowa, dpi=300, bbox_inches="tight")
    plt.close()


def rysuj_metryki_scenariusza(df_s, nazwa_scenariusza, sciezka_wyjsciowa):
    fig, axes = plt.subplots(1, 3, figsize=(15, 5))
    fig.suptitle(f"Porównanie metryk algorytmów – {nazwa_scenariusza}", fontsize=14)
    kolory = [STYLE.get(a, {}).get("color", "#555555") for a in df_s["Algorytm"]]

    metryki = [
        (axes[0], "MSE", "Błąd średniokwadratowy (MSE)", "MSE", "{:.4f}"),
        (axes[1], "MAXE", "Maksymalny błąd bezwzględny (MAXE)", "MAXE", "{:.2f}"),
        (axes[2], "Dostepnosc_proc", "Dostępność algorytmu (%)", "Dostępność [%]", "{:.1f}%"),
    ]

    for ax, kolumna, tytul, os_y, fmt in metryki:
        slupki = ax.bar(df_s["Algorytm"], df_s[kolumna], color=kolory)
        ax.set_title(tytul)
        ax.set_ylabel(os_y)
        ax.grid(axis="y", linestyle=":", alpha=0.6)
        ax.margins(y=0.18)
        if kolumna == "Dostepnosc_proc":
            ax.set_ylim(0, 115)
        for s in slupki:
            wysokosc = s.get_height()
            ax.annotate(fmt.format(wysokosc),
                        xy=(s.get_x() + s.get_width() / 2, wysokosc),
                        xytext=(0, 3), textcoords="offset points",
                        ha="center", va="bottom", fontsize=9)

    plt.tight_layout()
    plt.savefig(sciezka_wyjsciowa, dpi=300, bbox_inches="tight")
    plt.close()


# =========================================================
# CZĘŚĆ 1: WYKRESY DLA KAŻDEGO SCENARIUSZA Z OSOBNA
# =========================================================
df_wyniki = pd.read_csv("wyniki/wyniki_zbiorcze.csv")
df_wyniki = df_wyniki.drop(columns=["Czas_us"], errors="ignore")

wszystkie = ["Wiekszosciowy", "Sredniej Wazonej", "Wygladzajacy"]

for plik_id, nazwa_scenariusza in SCENARIUSZE:
    sciezka_csv = f"wyniki/{plik_id}_przebieg.csv"
    if not os.path.exists(sciezka_csv):
        continue

    folder = f"wykresy/{plik_id}"
    os.makedirs(folder, exist_ok=True)
    df_przebieg = pd.read_csv(sciezka_csv)

    # 1. Oddzielne wykresy dla każdego algorytmu
    rysuj_przebieg(df_przebieg, ["Wiekszosciowy"],
                   f"{nazwa_scenariusza}: Algorytm większościowy vs wzorzec",
                   f"{folder}/1a_przebieg_wiekszosciowy.png")

    rysuj_przebieg(df_przebieg, ["Sredniej Wazonej"],
                   f"{nazwa_scenariusza}: Algorytm średniej ważonej vs wzorzec",
                   f"{folder}/1b_przebieg_srednia_wazona.png")

    rysuj_przebieg(df_przebieg, ["Wygladzajacy"],
                   f"{nazwa_scenariusza}: Algorytm wygładzający vs wzorzec",
                   f"{folder}/1c_przebieg_wygladzajacy.png")

    # 2. Porównanie: Większościowy i Wygładzający
    rysuj_przebieg(df_przebieg, ["Wiekszosciowy", "Wygladzajacy"],
                   f"{nazwa_scenariusza}: Większościowy i wygładzający",
                   f"{folder}/2a_porownanie_wiekszosciowy_wygladzajacy.png")

    rysuj_bledy(df_przebieg, ["Wiekszosciowy", "Wygladzajacy"],
                f"{nazwa_scenariusza}: Błąd bezwzględny (większościowy i wygładzający)",
                f"{folder}/2b_bledy_wiekszosciowy_wygladzajacy.png")

    # 3. Porównanie wszystkich 3 algorytmów
    rysuj_przebieg(df_przebieg, wszystkie,
                   f"{nazwa_scenariusza}: Porównanie wszystkich algorytmów",
                   f"{folder}/3a_porownanie_wszystkie_3.png")

    rysuj_bledy(df_przebieg, wszystkie,
                f"{nazwa_scenariusza}: Błąd bezwzględny (wszystkie algorytmy)",
                f"{folder}/3b_bledy_wszystkie_3.png")

    # 4. Wykres metryk dla tego scenariusza
    df_s = df_wyniki[df_wyniki["Scenariusz"] == nazwa_scenariusza]
    if not df_s.empty:
        rysuj_metryki_scenariusza(df_s, nazwa_scenariusza, f"{folder}/4_porownanie_metryk.png")


# =========================================================
# CZĘŚĆ 2: ZBIORCZE PORÓWNANIE WSZYSTKICH SCENARIUSZY
# =========================================================
nazwy_scenariuszy = list(df_wyniki["Scenariusz"].unique())
x = np.arange(len(nazwy_scenariuszy))
szerokosc = 0.25

fig, axes = plt.subplots(1, 3, figsize=(18, 5.5))
fig.suptitle("Zbiorcze porównanie algorytmów we wszystkich scenariuszach", fontsize=14)

metryki_zbiorcze = [
    (axes[0], "MSE", "Błąd średniokwadratowy (MSE)", "MSE (skala log)", True),
    (axes[1], "MAXE", "Maksymalny błąd bezwzględny (MAXE)", "MAXE (skala log)", True),
    (axes[2], "Dostepnosc_proc", "Dostępność algorytmu (%)", "Dostępność [%]", False),
]

for ax, kolumna, tytul, os_y, skala_log in metryki_zbiorcze:
    for i, alg in enumerate(wszystkie):
        df_alg = df_wyniki[df_wyniki["Algorytm"] == alg].set_index("Scenariusz")
        wartosci = [df_alg.loc[s, kolumna] if s in df_alg.index else 0 for s in nazwy_scenariuszy]
        s = STYLE[alg]
        ax.bar(x + (i - 1) * szerokosc, wartosci, szerokosc, label=s["label"], color=s["color"])

    ax.set_title(tytul)
    ax.set_ylabel(os_y)
    ax.set_xticks(x)
    ax.set_xticklabels([s.replace(" - ", "\n") for s in nazwy_scenariuszy], fontsize=9)
    ax.grid(axis="y", linestyle=":", alpha=0.6)
    if skala_log:
        ax.set_yscale("log")
    else:
        ax.set_ylim(0, 115)
    ax.legend(fontsize=8)

plt.tight_layout()
plt.savefig("wykresy/porownanie_wszystkich_scenariuszy.png", dpi=300, bbox_inches="tight")
plt.close()

# =========================================================
# CZĘŚĆ 3: EKSPORT ŁADNYCH TABEL DO FOLDERU 'tabelki/'
# =========================================================
os.makedirs("tabelki", exist_ok=True)

tabela = df_wyniki.copy()

# 1. Podmiana surowych nazw z CSV na ładne polskie podpisy
mapowanie_scenariuszy = {
    "Scenariusz 1 - Szum": "Scenariusz 1 – Szum",
    "Scenariusz 2 - Bledy grube": "Scenariusz 2 – Błędy grube",
    "Scenariusz 3 - Awaria": "Scenariusz 3 – Awaria",
    "Scenariusz 4 - Awaria i bledy": "Scenariusz 4 – Awaria i błędy",
}

mapowanie_algorytmow = {
    "Wiekszosciowy": "Większościowy",
    "Sredniej Wazonej": "Średniej ważonej",
    "Wygladzajacy": "Wygładzający",
}

tabela["Scenariusz"] = tabela["Scenariusz"].replace(mapowanie_scenariuszy)
tabela["Algorytm"] = tabela["Algorytm"].replace(mapowanie_algorytmow)

tabela = tabela.rename(columns={
    "Dostepnosc_proc": "Dostępność [%]"
})

# 2. Eksport do Excela (.xlsx) z wartościami liczbowymi
tabela_excel = tabela.copy()
tabela_excel["MSE"] = tabela_excel["MSE"].round(4)
tabela_excel["MAXE"] = tabela_excel["MAXE"].round(4)
tabela_excel["Dostępność [%]"] = tabela_excel["Dostępność [%]"].round(2)

try:
    tabela_excel.to_excel("tabelki/tabela_wyniki.xlsx", index=False)
except ImportError:
    print("Pominięto eksport .xlsx (zainstaluj openpyxl: pip install openpyxl)")

# 3. Formatowanie liczb jako tekstu do ładnego obrazka PNG (stała liczba miejsc po przecinku)
tabela_png = tabela.copy()
tabela_png["MSE"] = tabela_png["MSE"].map(lambda v: f"{v:.4f}")
tabela_png["MAXE"] = tabela_png["MAXE"].map(lambda v: f"{v:.4f}")
tabela_png["Dostępność [%]"] = tabela_png["Dostępność [%]"].map(lambda v: f"{v:.2f}%")

# 4. Eksport tabeli jako obrazek PNG z dopasowanymi szerokościami kolumn
fig, ax = plt.subplots(figsize=(12, 0.45 * len(tabela_png) + 1.2))
ax.axis("off")

# Szerokości 5 kolumn (suma = 1.0): Scenariusz i Algorytm są znacznie szersze
szerokosci = [0.32, 0.22, 0.16, 0.15, 0.15]

tbl = ax.table(
    cellText=tabela_png.values,
    colLabels=tabela_png.columns,
    colWidths=szerokosci,
    loc="center",
    cellLoc="center"
)
tbl.auto_set_font_size(False)
tbl.set_fontsize(10)
tbl.scale(1.0, 1.6)

for (row, col), cell in tbl.get_celld().items():
    if row == 0:
        cell.set_facecolor("#2c3e50")
        cell.set_text_props(color="white", weight="bold")
    elif row % 2 == 0:
        cell.set_facecolor("#f2f4f7")

plt.savefig("tabelki/tabela_wynikow.png", dpi=300, bbox_inches="tight")
plt.close()

print("Gotowe! Wykresy zapisano w 'wykresy/', a tabele w 'tabelki/'.")