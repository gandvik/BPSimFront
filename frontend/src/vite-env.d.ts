//Глобальные декларации типов для переменных окружения Vite
interface ImportMetaEnv {
    /*Базовый URL для подключения к бэкенд-API.
    * Значение берется из переменной `VITE_API_BASE_URL` в файле `.env`.
    */
    readonly VITE_API_BASE_URL: string;
}
//Расширение глобального интерфейса
interface ImportMeta {
    readonly env: ImportMetaEnv;
}