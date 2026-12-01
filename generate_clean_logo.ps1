Add-Type -AssemblyName System.Drawing

$srcPath = "C:\Users\User\.gemini\antigravity\brain\dafcc30a-fef2-497b-a7cb-bede145f41cc\.user_uploaded\media_1795623241391_21310bd0.jpg"
$resPath = "C:\Users\User\AndroidStudioProjects\MagangLog\app\src\main\res"

$src = [System.Drawing.Image]::FromFile($srcPath)
$w = $src.Width
$h = $src.Height

# Function to create rounded squircle / transparent cutout
function CreateCleanLogo($sourceImg, $targetSize, $destPath, $isRound = $false) {
    $bmp = New-Object System.Drawing.Bitmap($targetSize, $targetSize, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.Clear([System.Drawing.Color]::Transparent)

    $path = New-Object System.Drawing.Drawing2D.GraphicsPath

    # Calculate inner boundary inside the black border (inner margin ~ 1.8% on each side)
    $margin = [float]($targetSize * 0.02)
    $innerSize = [float]($targetSize - ($margin * 2))

    if ($isRound) {
        $path.AddEllipse($margin, $margin, $innerSize, $innerSize)
    } else {
        # Rounded squircle matching the white card shape exactly (radius ~ 22% of size)
        $radius = [float]($innerSize * 0.22)
        $diameter = [float]($radius * 2)

        $rect = New-Object System.Drawing.RectangleF($margin, $margin, $innerSize, $innerSize)

        $path.AddArc($rect.X, $rect.Y, $diameter, $diameter, 180, 90)
        $path.AddArc($rect.Right - $diameter, $rect.Y, $diameter, $diameter, 270, 90)
        $path.AddArc($rect.Right - $diameter, $rect.Bottom - $diameter, $diameter, $diameter, 0, 90)
        $path.AddArc($rect.X, $rect.Bottom - $diameter, $diameter, $diameter, 90, 90)
        $path.CloseFigure()
    }

    $g.SetClip($path)

    # Scale the source image so that the black outer border falls outside the clipped area
    # In the original 1024x1024 image, the actual white card starts at approx pixel 18 and ends at 1006 (inset ~18px)
    $insetRatio = 0.018
    $cropX = [float]($src.Width * $insetRatio)
    $cropY = [float]($src.Height * $insetRatio)
    $cropW = [float]($src.Width * (1.0 - 2.0 * $insetRatio))
    $cropH = [float]($src.Height * (1.0 - 2.0 * $insetRatio))

    $srcRect = New-Object System.Drawing.RectangleF($cropX, $cropY, $cropW, $cropH)
    $destRect = New-Object System.Drawing.RectangleF($margin, $margin, $innerSize, $innerSize)

    $g.DrawImage($sourceImg, $destRect, $srcRect, [System.Drawing.GraphicsUnit]::Pixel)

    $bmp.Save($destPath, [System.Drawing.Imaging.ImageFormat]::Png)
    $path.Dispose()
    $g.Dispose()
    $bmp.Dispose()
}

# 1. High-res transparent logo for in-app views
CreateCleanLogo $src 512 "$resPath\drawable\logo_maganglog.png" $false
CreateCleanLogo $src 256 "$resPath\drawable\ic_maganglog_app.png" $false

# 2. Launcher icons for all screen densities (both square rounded & circular)
$densities = @{
    "mipmap-mdpi" = 48
    "mipmap-hdpi" = 72
    "mipmap-xhdpi" = 96
    "mipmap-xxhdpi" = 144
    "mipmap-xxxhdpi" = 192
}

foreach ($folder in $densities.Keys) {
    $size = $densities[$folder]
    $dir = Join-Path $resPath $folder
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir | Out-Null }
    
    # Clean squircle without black border
    CreateCleanLogo $src $size (Join-Path $dir "ic_launcher.png") $false
    # Clean circle without black border
    CreateCleanLogo $src $size (Join-Path $dir "ic_launcher_round.png") $true
}

$src.Dispose()
Write-Host "Clean borderless logo generated successfully across all folders!"
