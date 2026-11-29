package com.example.proyectom.model

data class Product(
    val id: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val category: String = "",
    val description: String = "",
    val imagePath: String = "",
    val imageUrl: String = "",
    val sellerId: String = "",
    val sellerName: String = ""
)

object ProductCategories {
    const val DEFAULT = "Otros"

    val ALL: List<String> = listOf(
        "Electrónica",
        "Computación",
        "Celulares y Tablets",
        "Ropa",
        "Calzado y Accesorios",
        "Hogar",
        "Electrodomésticos",
        "Muebles",
        "Deportes y Fitness",
        "Juguetes y Juegos",
        "Belleza y Cuidado Personal",
        "Libros y Revistas",
        "Vehículos y Autopartes",
        "Herramientas",
        "Mascotas",
        "Bebés y Niños",
        "Instrumentos Musicales",
        "Jardín y Exterior",
        "Oficina y Papelería",
        "Alimentos y Bebidas",
        DEFAULT
    )
}

data class CartItem(
    val product: Product,
    val quantity: Int
) {
    val subtotal: Double get() = product.price * quantity
}

data class Order(
    val id: String,
    val customerName: String,
    val items: List<CartItem>,
    val paymentMethod: String,
    val expressDelivery: Boolean,
    val giftWrap: Boolean,
    val taxInvoice: Boolean,
    val deliveryTime: String,
    val totalAmount: Double,
    val date: String
)
