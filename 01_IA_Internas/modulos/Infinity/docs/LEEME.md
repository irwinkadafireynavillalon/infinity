# KDF-LX-AO · restaurar Infinity (KDF-LUX CLI) en un Termux nuevo
1. git clone https://github.com/irwinkadafireynavillalon/KDF-LX-AO ~/Enpresa-O
2. pkg install $(cat ~/Enpresa-O/01_IA_Internas/Infinity/termux-paquetes.txt)
3. pip install -r ~/Enpresa-O/01_IA_Internas/Infinity/requirements.txt
4. cat ~/Enpresa-O/01_IA_Internas/Infinity/bashrc_infinity.sh >> ~/.bashrc
5. Poner la llave de Supabase en Infinity/.env (no se sube) y bajar un modelo GGUF a 01_IA_Internas/models/Modelos_GGUF
6. Abrir Termux nuevo y escribir: Infinity
