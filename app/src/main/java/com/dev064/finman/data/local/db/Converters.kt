package com.dev064.finman.data.local.db

import androidx.room.TypeConverter
import com.dev064.finman.data.model.TransactionCategory
import com.dev064.finman.data.model.TransactionType

class Converters {
    @TypeConverter fun fromType(value: TransactionType): String = value.name
    @TypeConverter fun toType(value: String): TransactionType = TransactionType.valueOf(value)

    @TypeConverter fun fromCategory(value: TransactionCategory): String = value.name
    @TypeConverter fun toCategory(value: String): TransactionCategory = TransactionCategory.valueOf(value)
}
